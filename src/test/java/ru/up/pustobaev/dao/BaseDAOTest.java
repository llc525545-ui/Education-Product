package ru.up.pustobaev.dao;

import org.junit.Test;

import java.sql.SQLException;

import static org.junit.Assert.assertEquals;

/** Проверка перевода кодов ошибок PostgreSQL в понятные пользователю сообщения. */
public class BaseDAOTest {

    @Test
    public void uniqueViolation() {
        assertEquals("Не удалось добавить пользователя: такая запись уже существует.",
                BaseDAO.translate("Не удалось добавить пользователя", new SQLException("dup", "23505")));
    }

    @Test
    public void foreignKeyViolation() {
        assertEquals("Удаление: запись используется в других таблицах (связанные данные).",
                BaseDAO.translate("Удаление", new SQLException("fk", "23503")));
    }

    @Test
    public void plpgsqlRaiseMessageIsShownAsIs() {
        SQLException e = new SQLException("ERROR: Недостаточно пластика. Нужно: 210 г, осталось: 150 г.\n"
                + "  Where: PL/pgSQL function fn_startprintjob", "P0001");
        assertEquals("Недостаточно пластика. Нужно: 210 г, осталось: 150 г.", BaseDAO.translate("x", e));
    }

    @Test
    public void valueTooLongAndTimeout() {
        assertEquals("Сохранение: значение слишком длинное для поля.",
                BaseDAO.translate("Сохранение", new SQLException("too long", "22001")));
        assertEquals("Загрузка: превышено время ожидания ответа сервера БД.",
                BaseDAO.translate("Загрузка", new SQLException("canceled", "57014")));
        assertEquals("Запуск: конфликт одновременного изменения данных, повторите действие.",
                BaseDAO.translate("Запуск", new SQLException("deadlock", "40P01")));
    }

    @Test
    public void connectionFailure() {
        assertEquals("Загрузка: нет соединения с сервером БД.",
                BaseDAO.translate("Загрузка", new SQLException("refused", "08001")));
    }
}
