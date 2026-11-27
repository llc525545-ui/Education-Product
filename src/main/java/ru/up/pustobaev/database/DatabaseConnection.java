package ru.up.pustobaev.database;

import ru.up.pustobaev.service.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Фабрика подключений к PostgreSQL. Параметры берутся из config.properties:
 * db.url, db.user, db.password — учётные данные больше не хранятся в исходном коде.
 * Открытие подключения повторяется при временной недоступности сервера (RetryPolicy),
 * для каждого подключения задаются тайм-ауты соединения и чтения.
 */
public final class DatabaseConnection {
    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/3dprint";

    private DatabaseConnection() { }

    public static Connection getConnection() throws SQLException {
        return RetryPolicy.fromConfig().execute("Подключение к БД", DatabaseConnection::open,
                RetryPolicy::isConnectFailure);
    }

    /** Одна попытка открыть подключение. */
    static Connection open() throws SQLException {
        String url = AppConfig.get("db.url", DEFAULT_URL);
        Properties props = new Properties();
        props.setProperty("user", AppConfig.get("db.user", "postgres"));
        props.setProperty("password", AppConfig.get("db.password", ""));
        // тайм-аут установки соединения (Connection Timeout), с
        props.setProperty("connectTimeout", String.valueOf(AppConfig.getInt("db.connectTimeoutSec", 5)));
        // тайм-аут ожидания ответа сервера: «зависший» запрос не блокирует приложение бесконечно
        props.setProperty("socketTimeout", String.valueOf(AppConfig.getInt("db.socketTimeoutSec", 30)));
        props.setProperty("ApplicationName", "3D Print Service");
        DriverManager.setLoginTimeout(AppConfig.getInt("db.connectTimeoutSec", 5));
        return DriverManager.getConnection(url, props);
    }

    /** Быстрая проверка доступности БД (используется при старте и в /api/health), без повторов. */
    public static boolean isAvailable() {
        try (Connection c = open()) {
            return c.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }
}
