package ru.up.pustobaev.database;

import ru.up.pustobaev.service.AppConfig;

import java.sql.SQLException;
import java.sql.SQLRecoverableException;
import java.sql.SQLTransientException;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * Механизм повторных попыток (retry) для операций с БД.
 * Повторяются только временные (transient) ошибки: потеря связи с сервером,
 * перезапуск сервера, взаимоблокировка, конфликт сериализации, исчерпание подключений.
 * Задержка между попытками растёт экспоненциально: delay, delay*2, delay*4 ...
 */
public final class RetryPolicy {
    private static final Logger LOG = Logger.getLogger(RetryPolicy.class.getName());

    /** Действие с БД, которое может выбросить SQLException. */
    @FunctionalInterface
    public interface SqlAction<T> {
        T run() throws SQLException;
    }

    /** Ожидание между попытками (подменяется в тестах, чтобы не ждать реально). */
    @FunctionalInterface
    interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }

    private final int maxAttempts;
    private final long initialDelayMs;
    private final Sleeper sleeper;

    RetryPolicy(int maxAttempts, long initialDelayMs, Sleeper sleeper) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("Число попыток должно быть не меньше 1");
        }
        this.maxAttempts = maxAttempts;
        this.initialDelayMs = Math.max(0, initialDelayMs);
        this.sleeper = sleeper;
    }

    /** Политика из config.properties: db.retry.attempts (по умолчанию 3), db.retry.delayMs (500). */
    public static RetryPolicy fromConfig() {
        return new RetryPolicy(AppConfig.getInt("db.retry.attempts", 3),
                AppConfig.getInt("db.retry.delayMs", 500), Thread::sleep);
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    /** Задержка перед попыткой номер attempt + 1 (attempt начинается с 1). */
    long delayBefore(int attempt) {
        return initialDelayMs << Math.min(attempt - 1, 10);
    }

    /**
     * Выполняет действие; при ошибке, удовлетворяющей retryIf, повторяет его
     * до maxAttempts раз. Последняя ошибка пробрасывается вызывающему коду.
     */
    public <T> T execute(String operation, SqlAction<T> action, Predicate<SQLException> retryIf) throws SQLException {
        int attempt = 1;
        while (true) {
            try {
                T result = action.run();
                if (attempt > 1) {
                    LOG.info(operation + ": выполнено с попытки " + attempt);
                }
                return result;
            } catch (SQLException e) {
                if (attempt >= maxAttempts || !retryIf.test(e)) {
                    throw e;
                }
                long delay = delayBefore(attempt);
                LOG.warning(operation + ": попытка " + attempt + " из " + maxAttempts + " не удалась (SQLState="
                        + e.getSQLState() + ": " + e.getMessage() + "), повтор через " + delay + " мс");
                try {
                    sleeper.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
                attempt++;
            }
        }
    }

    /** Не удалось открыть подключение (сервер недоступен, перезапускается, нет свободных подключений). */
    public static boolean isConnectFailure(SQLException e) {
        String msg = e.getMessage();
        if (msg != null && msg.startsWith("No suitable driver")) {
            return false; // ошибка конфигурации (нет драйвера / неверный db.url) — повтор бесполезен
        }
        String s = e.getSQLState();
        if (isTimeout(e) && !"08001".equals(s)) {
            return false;
        }
        return e instanceof SQLTransientException
                || s != null && (s.equals("08001") || s.equals("08004") || s.equals("57P03") || s.equals("53300"));
    }

    /**
     * Истёк тайм-аут ожидания ответа сервера (socketTimeout). Драйвер сообщает его кодом 08006,
     * как и обрыв связи, но это не обрыв: сервер жив, а запрос ждёт блокировку или выполняется долго.
     * Повтор только удлинит ожидание, поэтому такая ошибка не считается временной.
     */
    public static boolean isTimeout(SQLException e) {
        if ("57014".equals(e.getSQLState())) {
            return true;
        }
        for (Throwable c = e.getCause(); c != null; c = c.getCause()) {
            if (c instanceof java.net.SocketTimeoutException) {
                return true;
            }
        }
        return false;
    }

    /** Связь потеряна во время выполнения запроса (обрыв сокета, сервер остановлен администратором). */
    public static boolean isConnectionLost(SQLException e) {
        if (isTimeout(e)) {
            return false;
        }
        String s = e.getSQLState();
        return e instanceof SQLRecoverableException
                || s != null && (s.equals("08003") || s.equals("08006") || s.equals("57P01") || s.equals("57P02"));
    }

    /** Транзакция откачена сервером и её можно безопасно выполнить заново. */
    public static boolean isRolledBack(SQLException e) {
        String s = e.getSQLState();
        return "40001".equals(s) || "40P01".equals(s);
    }

    /** Любая временная ошибка — для операций только чтения (их повтор не меняет данные). */
    public static boolean isTransient(SQLException e) {
        return isConnectFailure(e) || isConnectionLost(e) || isRolledBack(e);
    }
}
