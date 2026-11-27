package ru.up.pustobaev.api;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Интеграционные тесты REST API: настоящий HTTP-сервер и настоящий HTTP-клиент,
 * источник данных — заглушка в памяти (тест не зависит от состояния БД).
 */
public class ApiServerIntegrationTest {
    private static final String KEY = "test-key";
    private ApiServer server;
    private ApiClient client;
    private FakeData data;

    /** Хранилище в памяти с теми же бизнес-правилами, что и fn_startprintjob. */
    static class FakeData implements ApiDataSource {
        final List<Map<String, Object>> jobs = new ArrayList<>();
        int plastic = 100;
        boolean printerFree = true;

        @Override public boolean isDatabaseAvailable() { return true; }

        @Override public List<Map<String, Object>> approvedModels() {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", 1);
            m.put("name", "Фигурка дракона");
            m.put("weightGrams", 52);
            return List.of(m);
        }

        @Override public Map<String, Object> stats() {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("jobs", jobs.size());
            return s;
        }

        @Override public List<Map<String, Object>> jobsOfUser(int userId) {
            return jobs;
        }

        @Override public int startJob(int userId, int modelId, int printerId, int materialId) {
            if (!printerFree) {
                throw new IllegalStateException("Принтер занят или на обслуживании (статус: Printing).");
            }
            if (plastic < 52) {
                throw new IllegalStateException("Недостаточно пластика. Нужно: 52 г, осталось: " + plastic + " г.");
            }
            plastic -= 52;
            printerFree = false;
            Map<String, Object> j = new LinkedHashMap<>();
            j.put("id", jobs.size() + 1);
            j.put("status", "Printing");
            jobs.add(j);
            return jobs.size();
        }
    }

    @Before
    public void setUp() throws Exception {
        data = new FakeData();
        server = new ApiServer(data, 0, KEY); // порт 0 — свободный порт, выбранный ОС
        server.start();
        client = new ApiClient("http://127.0.0.1:" + server.getPort() + "/api", KEY);
    }

    @After
    public void tearDown() {
        server.stop();
    }

    private static Map<String, Object> body(int u, int m, int p, int mat) {
        Map<String, Object> b = new LinkedHashMap<>();
        b.put("userId", u);
        b.put("modelId", m);
        b.put("printerId", p);
        b.put("materialId", mat);
        return b;
    }

    @Test
    public void healthWithoutKey() throws Exception {
        ApiClient anonymous = new ApiClient("http://127.0.0.1:" + server.getPort() + "/api", null);
        ApiClient.Response r = anonymous.get("/health");
        assertEquals(200, r.status());
        assertEquals("UP", r.json().get("status"));
    }

    @Test
    public void protectedEndpointRequiresKey() throws Exception {
        ApiClient wrong = new ApiClient("http://127.0.0.1:" + server.getPort() + "/api", "bad");
        assertEquals(401, wrong.get("/models").status());
    }

    @Test
    public void getModelsReturnsJsonArray() throws Exception {
        ApiClient.Response r = client.get("/models");
        assertEquals(200, r.status());
        assertTrue(r.body().startsWith("[") && r.body().contains("Фигурка дракона"));
    }

    @Test
    public void postJobCreatesJobAndChangesState() throws Exception {
        ApiClient.Response r = client.post("/jobs", body(2, 1, 1, 1));
        assertEquals(201, r.status());
        assertEquals(1L, r.json().get("jobId"));
        assertEquals(48, data.plastic);
        assertEquals("{\"jobs\":1}", client.get("/stats").body());
    }

    @Test
    public void businessRuleViolationReturns409() throws Exception {
        assertEquals(201, client.post("/jobs", body(2, 1, 1, 1)).status());
        ApiClient.Response second = client.post("/jobs", body(2, 1, 1, 1));
        assertEquals(409, second.status());
        assertTrue(second.json().get("error").toString().startsWith("Принтер занят"));
    }

    @Test
    public void invalidBodyReturns400() throws Exception {
        Map<String, Object> b = body(2, 1, 1, 1);
        b.remove("printerId");
        ApiClient.Response r = client.post("/jobs", b);
        assertEquals(400, r.status());
        assertTrue(r.json().get("error").toString().contains("printerId"));
    }

    @Test
    public void unknownPathAndWrongMethod() throws Exception {
        assertEquals(404, client.get("/unknown").status());
        assertEquals(405, client.get("/jobs").status());
    }
}
