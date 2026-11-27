package ru.up.pustobaev.database;

import org.junit.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** Модульные тесты механизма повторных попыток. Ожидание подменено, тесты выполняются мгновенно. */
public class RetryPolicyTest {
    private final List<Long> delays = new ArrayList<>();
    private final RetryPolicy policy = new RetryPolicy(3, 500, delays::add);

    private static SQLException err(String state) {
        return new SQLException("ошибка " + state, state);
    }

    @Test
    public void succeedsAfterTwoConnectionFailures() throws SQLException {
        int[] calls = {0};
        String result = policy.execute("тест", () -> {
            if (++calls[0] < 3) {
                throw err("08001");
            }
            return "OK";
        }, RetryPolicy::isConnectFailure);
        assertEquals("OK", result);
        assertEquals(3, calls[0]);
        assertEquals(List.of(500L, 1000L), delays); // экспоненциальная задержка
    }

    @Test
    public void givesUpAfterMaxAttempts() {
        int[] calls = {0};
        try {
            policy.execute("тест", () -> {
                calls[0]++;
                throw err("08006");
            }, RetryPolicy::isConnectionLost);
            fail("ожидалось исключение");
        } catch (SQLException e) {
            assertEquals("08006", e.getSQLState());
        }
        assertEquals(3, calls[0]);
    }

    @Test
    public void integrityErrorIsNotRetried() {
        int[] calls = {0};
        try {
            policy.execute("тест", () -> {
                calls[0]++;
                throw err("23505");
            }, RetryPolicy::isTransient);
            fail("ожидалось исключение");
        } catch (SQLException e) {
            assertEquals("23505", e.getSQLState());
        }
        assertEquals(1, calls[0]);
        assertTrue(delays.isEmpty());
    }

    @Test
    public void classificationOfSqlStates() {
        assertTrue(RetryPolicy.isConnectFailure(err("08001")));
        assertTrue(RetryPolicy.isConnectFailure(err("53300")));
        assertTrue(RetryPolicy.isConnectionLost(err("08006")));
        assertTrue(RetryPolicy.isConnectionLost(err("57P01")));
        assertTrue(RetryPolicy.isRolledBack(err("40P01")));
        assertTrue(RetryPolicy.isRolledBack(err("40001")));
        assertFalse(RetryPolicy.isTransient(err("23505")));
        assertFalse(RetryPolicy.isTransient(err("42601")));
        assertFalse(RetryPolicy.isTransient(err("P0001")));
        assertFalse(RetryPolicy.isTransient(err("28P01"))); // неверный пароль БД
        assertFalse(RetryPolicy.isConnectFailure(new SQLException("No suitable driver found for jdbc:x", "08001")));
    }

    @Test
    public void writeIsNotRetriedOnConnectionLoss() {
        int[] calls = {0};
        try {
            policy.execute("запись", () -> {
                calls[0]++;
                throw err("08006");
            }, RetryPolicy::isRolledBack);
            fail("ожидалось исключение");
        } catch (SQLException e) {
            assertEquals(1, calls[0]);
        }
    }

    @Test
    public void socketTimeoutIsNotConnectionLoss() {
        SQLException e = new SQLException("I/O error", "08006", new java.net.SocketTimeoutException("Read timed out"));
        assertTrue(RetryPolicy.isTimeout(e));
        assertFalse(RetryPolicy.isConnectionLost(e)); // найдено тестом FT-08: раньше чтение повторялось 3 раза по 30 с
        assertFalse(RetryPolicy.isTransient(e));
        assertTrue(RetryPolicy.isConnectionLost(err("08006")));
    }

    @Test(expected = IllegalArgumentException.class)
    public void zeroAttemptsRejected() {
        new RetryPolicy(0, 100, ms -> { });
    }
}
