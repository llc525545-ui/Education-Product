package ru.up.pustobaev.dao;

import ru.up.pustobaev.database.DatabaseConnection;
import ru.up.pustobaev.database.RetryPolicy;
import ru.up.pustobaev.exception.DataAccessException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Общая логика DAO: открытие подключения, параметризованный запрос,
 * журналирование и преобразование SQLException в DataAccessException.
 * Устраняет дублирование try/catch в каждом методе (принцип DRY).
 */
public abstract class BaseDAO {
    protected final Logger log = Logger.getLogger(getClass().getName());

    @FunctionalInterface
    protected interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    @FunctionalInterface
    protected interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    protected static final Binder NO_PARAMS = ps -> { };

    /** Политика повторных попыток при временных ошибках БД. */
    protected final RetryPolicy retry = RetryPolicy.fromConfig();

    /**
     * Запрос на чтение. Повтор при обрыве связи во время выполнения безопасен:
     * чтение не изменяет данные (идемпотентная операция).
     */
    protected <T> List<T> query(String sql, Binder binder, RowMapper<T> mapper, String errorMessage) {
        try {
            return retry.execute(errorMessage, () -> {
                List<T> list = new ArrayList<>();
                try (Connection c = DatabaseConnection.getConnection();
                     PreparedStatement ps = c.prepareStatement(sql)) {
                    binder.bind(ps);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            list.add(mapper.map(rs));
                        }
                    }
                }
                return list;
            }, e -> RetryPolicy.isConnectionLost(e) || RetryPolicy.isRolledBack(e));
        } catch (SQLException e) {
            throw fail(errorMessage, sql, e);
        }
    }

    protected <T> T queryOne(String sql, Binder binder, RowMapper<T> mapper, String errorMessage) {
        List<T> list = query(sql, binder, mapper, errorMessage);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * Изменение данных. Повторяется только транзакция, которую сервер гарантированно откатил
     * (взаимоблокировка 40P01, конфликт сериализации 40001). При обрыве связи во время записи
     * неизвестно, была ли она зафиксирована, поэтому автоматический повтор не выполняется —
     * пользователь получает сообщение об ошибке (защита от дублирования записей).
     */
    protected int update(String sql, Binder binder, String errorMessage) {
        try {
            return retry.execute(errorMessage, () -> {
                try (Connection c = DatabaseConnection.getConnection();
                     PreparedStatement ps = c.prepareStatement(sql)) {
                    binder.bind(ps);
                    int n = ps.executeUpdate();
                    log.fine(() -> "SQL выполнен, затронуто строк: " + n);
                    return n;
                }
            }, RetryPolicy::isRolledBack);
        } catch (SQLException e) {
            throw fail(errorMessage, sql, e);
        }
    }

    protected DataAccessException fail(String userMessage, String sql, SQLException e) {
        log.log(Level.SEVERE, userMessage + " | SQLState=" + e.getSQLState() + " | SQL: "
                + sql.replaceAll("\\s+", " ").trim(), e);
        return new DataAccessException(translate(userMessage, e), e);
    }

    /** Понятное сообщение по коду ошибки PostgreSQL. */
    static String translate(String base, SQLException e) {
        String state = e.getSQLState();
        if (RetryPolicy.isTimeout(e) && !"08001".equals(state)) {
            return base + ": превышено время ожидания ответа сервера БД.";
        }
        if (state == null) {
            return base + ". Проверьте подключение к базе данных.";
        }
        return switch (state) {
            case "23505" -> base + ": такая запись уже существует.";
            case "23503" -> base + ": запись используется в других таблицах (связанные данные).";
            case "23514" -> base + ": значение нарушает ограничение допустимых значений.";
            case "23502" -> base + ": не заполнено обязательное поле.";
            case "22001" -> base + ": значение слишком длинное для поля.";
            case "28P01", "28000" -> base + ": ошибка аутентификации на сервере БД (проверьте db.user и db.password).";
            case "42501" -> base + ": недостаточно прав доступа.";
            case "40001", "40P01" -> base + ": конфликт одновременного изменения данных, повторите действие.";
            case "53300" -> base + ": сервер БД перегружен (нет свободных подключений).";
            case "57014" -> base + ": превышено время ожидания ответа сервера БД.";
            case "57P01", "57P02", "57P03" -> base + ": сервер БД перезапускается, повторите позже.";
            case "P0001" -> firstLine(e.getMessage());
            default -> state.startsWith("08")
                    ? base + ": нет соединения с сервером БД."
                    : base + ".";
        };
    }

    /** Сообщение RAISE EXCEPTION из PL/pgSQL без префикса «ERROR:» и строк Where. */
    static String firstLine(String msg) {
        if (msg == null) {
            return "Ошибка выполнения операции.";
        }
        String line = msg.split("\\R")[0];
        return line.replaceFirst("^(ERROR|ОШИБКА):\\s*", "");
    }
}
