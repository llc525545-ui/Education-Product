package ru.up.pustobaev;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;
import ru.up.pustobaev.api.ApiServer;
import ru.up.pustobaev.api.DbApiDataSource;
import ru.up.pustobaev.dao.UserDAO;
import ru.up.pustobaev.database.DatabaseConnection;
import ru.up.pustobaev.model.AuthUser;
import ru.up.pustobaev.service.AppConfig;
import ru.up.pustobaev.service.AppLogger;
import ru.up.pustobaev.service.RememberMe;
import ru.up.pustobaev.service.SessionManager;
import ru.up.pustobaev.ui.Navigator;
import ru.up.pustobaev.ui.Ui;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MainApp extends Application {
    private static final int DEFAULT_API_PORT = 8085;
    private static final Logger LOG = Logger.getLogger(MainApp.class.getName());
    private ApiServer apiServer;

    @Override
    public void init() {
        AppLogger.init();
        LOG.info("Запуск 3D Print Service, Java " + System.getProperty("java.version"));
        // Глобальный перехватчик: необработанное исключение не «роняет» приложение молча
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            LOG.log(Level.SEVERE, "Необработанное исключение в потоке " + t.getName(), e);
            if (Platform.isFxApplicationThread()) {
                Platform.runLater(() -> Ui.error("Произошла непредвиденная ошибка: " + e
                        + "\nПодробности записаны в журнал logs/app-0.log"));
            }
        });
        startApi();
    }

    private void startApi() {
        if (!AppConfig.getBool("api.enabled", true)) {
            LOG.info("REST API отключён в настройках (api.enabled=false)");
            return;
        }
        try {
            apiServer = new ApiServer(new DbApiDataSource(), AppConfig.getInt("api.port", DEFAULT_API_PORT),
                    AppConfig.get("api.key", ""));
            apiServer.start();
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Не удалось запустить REST API (порт занят?)", e);
        }
    }

    @Override
    public void start(Stage stage) throws Exception {
        // 1. Сразу показываем экран входа — окно появляется мгновенно, без обращения к БД
        Navigator.toLogin(stage);

        // 2. Если есть сохранённый токен — проверяем его в фоне
        int savedId = RememberMe.getUserId();
        String savedToken = RememberMe.getToken();
        Thread t = new Thread(() -> {
            if (!DatabaseConnection.isAvailable()) {
                LOG.severe("База данных недоступна: проверьте db.url, db.user, db.password в config.properties");
                Platform.runLater(() -> Ui.warn("Нет подключения к базе данных PostgreSQL.\n"
                        + "Проверьте, что сервер запущен, и параметры db.* в файле config.properties."));
                return;
            }
            if (savedId == -1 || savedToken == null) {
                return;
            }
            try {
                AuthUser user = new UserDAO().findByToken(savedId, savedToken);
                if (user == null) {
                    RememberMe.clear();
                    return;
                }
                Platform.runLater(() -> {
                    SessionManager.setCurrentUser(user.getEmail(), user.getFio(), user.getUserId(), user.getRole());
                    LOG.info("Автовход по сохранённому токену: " + user.getEmail());
                    Ui.run("Автовход", () -> Navigator.toWorkspace(stage, SessionManager.isAdmin()));
                });
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Не удалось проверить сохранённый вход", e);
            }
        }, "startup-check");
        t.setDaemon(true);
        t.start();
    }

    @Override
    public void stop() {
        if (apiServer != null) {
            apiServer.stop();
        }
        LOG.info("Приложение завершено");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
