package ru.up.pustobaev.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import ru.up.pustobaev.util.JsonUtil;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Встроенный REST API сервиса 3D-печати (новая функция №4).
 * Работает на 127.0.0.1 и использует встроенный в JDK HTTP-сервер.
 *
 *  GET  /api/health                 — состояние сервиса и БД (без ключа)
 *  GET  /api/models                 — одобренные модели каталога
 *  GET  /api/stats                  — сводная статистика
 *  GET  /api/users/{id}/jobs        — задания пользователя
 *  POST /api/jobs                   — запуск печати {"userId","modelId","printerId","materialId"}
 *
 * Все методы, кроме /api/health, требуют заголовок X-Api-Key.
 */
public class ApiServer {
    private static final Logger LOG = Logger.getLogger(ApiServer.class.getName());
    private static final Pattern USER_JOBS = Pattern.compile("^/api/users/(\\d+)/jobs/?$");
    private static final int MAX_BODY = 64 * 1024;

    private final ApiDataSource data;
    private final String apiKey;
    private final HttpServer server;

    public ApiServer(ApiDataSource data, int port, String apiKey) throws IOException {
        this.data = data;
        this.apiKey = apiKey;
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        this.server.createContext("/api", this::handle);
        this.server.setExecutor(Executors.newFixedThreadPool(4, r -> {
            Thread t = new Thread(r, "api-worker");
            t.setDaemon(true);
            return t;
        }));
    }

    public void start() {
        server.start();
        LOG.info("REST API запущен: http://127.0.0.1:" + getPort() + "/api");
    }

    public void stop() {
        server.stop(0);
        LOG.info("REST API остановлен");
    }

    public int getPort() {
        return server.getAddress().getPort();
    }

    private void handle(HttpExchange ex) throws IOException {
        long t0 = System.currentTimeMillis();
        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();
        int status;
        try {
            status = route(ex, method, path);
        } catch (IllegalArgumentException e) {
            status = send(ex, 400, error(e.getMessage()));
        } catch (IllegalStateException e) {
            status = send(ex, 409, error(e.getMessage()));
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Ошибка обработки запроса " + method + " " + path, e);
            status = send(ex, 500, error("Внутренняя ошибка сервера"));
        }
        LOG.info(method + " " + path + " -> " + status + " (" + (System.currentTimeMillis() - t0) + " мс)");
    }

    private int route(HttpExchange ex, String method, String path) throws IOException {
        if ("/api/health".equals(path)) {
            if (!"GET".equals(method)) {
                return methodNotAllowed(ex);
            }
            Map<String, Object> r = new LinkedHashMap<>();
            boolean db = data.isDatabaseAvailable();
            r.put("status", db ? "UP" : "DEGRADED");
            r.put("database", db);
            return send(ex, 200, r);
        }
        if (!authorized(ex)) {
            return send(ex, 401, error("Требуется корректный заголовок X-Api-Key"));
        }
        if ("/api/models".equals(path)) {
            return "GET".equals(method) ? send(ex, 200, data.approvedModels()) : methodNotAllowed(ex);
        }
        if ("/api/stats".equals(path)) {
            return "GET".equals(method) ? send(ex, 200, data.stats()) : methodNotAllowed(ex);
        }
        Matcher m = USER_JOBS.matcher(path);
        if (m.matches()) {
            if (!"GET".equals(method)) {
                return methodNotAllowed(ex);
            }
            return send(ex, 200, data.jobsOfUser(Integer.parseInt(m.group(1))));
        }
        if ("/api/jobs".equals(path)) {
            if (!"POST".equals(method)) {
                return methodNotAllowed(ex);
            }
            Map<String, Object> body = JsonUtil.parseObject(readBody(ex));
            int jobId = data.startJob(intField(body, "userId"), intField(body, "modelId"),
                    intField(body, "printerId"), intField(body, "materialId"));
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("jobId", jobId);
            r.put("status", "Printing");
            return send(ex, 201, r);
        }
        return send(ex, 404, error("Ресурс не найден: " + path));
    }

    private boolean authorized(HttpExchange ex) {
        String key = ex.getRequestHeaders().getFirst("X-Api-Key");
        return apiKey != null && !apiKey.isBlank() && apiKey.equals(key);
    }

    private int methodNotAllowed(HttpExchange ex) throws IOException {
        return send(ex, 405, error("Метод не поддерживается для этого ресурса"));
    }

    static int intField(Map<String, Object> body, String name) {
        Object v = body.get(name);
        if (v instanceof Number n && n.doubleValue() == Math.floor(n.doubleValue()) && n.longValue() > 0) {
            return n.intValue();
        }
        throw new IllegalArgumentException("Поле " + name + " обязательно и должно быть положительным целым числом");
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            byte[] bytes = in.readNBytes(MAX_BODY + 1);
            if (bytes.length > MAX_BODY) {
                throw new IllegalArgumentException("Слишком большое тело запроса");
            }
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    private static Map<String, Object> error(String message) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("error", message);
        return r;
    }

    private static int send(HttpExchange ex, int status, Object body) throws IOException {
        byte[] bytes = JsonUtil.toJson(body instanceof List<?> || body instanceof Map<?, ?> ? body : String.valueOf(body))
                .getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
        return status;
    }
}
