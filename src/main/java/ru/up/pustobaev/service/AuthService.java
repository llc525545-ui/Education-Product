package ru.up.pustobaev.service;

import org.mindrot.jbcrypt.BCrypt;
import ru.up.pustobaev.dao.UserDAO;
import ru.up.pustobaev.model.AuthUser;

import java.util.logging.Logger;

/**
 * Авторизация с защитой от подбора пароля (новая функция №2).
 * Счётчик неудачных попыток и блокировку ведёт БД (триггер trg_login_attempt),
 * сервис проверяет состояние учётной записи и формирует сообщение пользователю.
 */
public class AuthService {
    private static final Logger LOG = Logger.getLogger(AuthService.class.getName());

    public enum Status { OK, WRONG_CREDENTIALS, LOCKED, BLOCKED }

    public record AuthResult(Status status, AuthUser user, String message) { }

    private final UserDAO userDAO;

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public AuthResult authenticate(String email, String password) {
        UserDAO.LoginRecord rec = userDAO.findForLogin(email);
        if (rec == null) {
            LOG.warning("Попытка входа с несуществующим Email: " + forLog(email));
            return decide("NOT_FOUND", false, null, null);
        }
        if (!"OK".equals(rec.state())) {
            LOG.warning("Попытка входа в заблокированную учётную запись: " + forLog(email) + " (" + rec.state() + ")");
            return decide(rec.state(), false, rec.lockedUntil(), null);
        }
        boolean match = checkPassword(password, rec.passwordHash());
        userDAO.registerLoginAttempt(email, match);
        if (!match) {
            LOG.warning("Неверный пароль для " + forLog(email));
            // после записи попытки триггер мог заблокировать учётную запись — перечитываем состояние
            UserDAO.LoginRecord after = userDAO.findForLogin(email);
            String state = after == null ? "OK" : after.state();
            return decide(state, false, after == null ? null : after.lockedUntil(), null);
        }
        LOG.info("Успешный вход: " + forLog(email) + " (роль " + rec.role() + ")");
        return decide("OK", true, null, rec.toAuthUser());
    }

    static boolean checkPassword(String password, String hash) {
        if (hash == null || hash.isBlank() || password == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(password, hash);
        } catch (IllegalArgumentException e) {
            LOG.warning("Некорректный формат хэша пароля в БД");
            return false;
        }
    }

    /** Чистая функция принятия решения — покрыта модульными тестами. */
    public static AuthResult decide(String accountState, boolean passwordMatches, String lockedUntil, AuthUser user) {
        if ("BLOCKED".equals(accountState)) {
            return new AuthResult(Status.BLOCKED, null,
                    "Учётная запись заблокирована. Обратитесь к администратору.");
        }
        if ("LOCKED".equals(accountState)) {
            return new AuthResult(Status.LOCKED, null, "Слишком много неудачных попыток. Вход заблокирован"
                    + (lockedUntil != null ? " до " + lockedUntil : " на 15 минут") + ".");
        }
        if (passwordMatches && user != null) {
            return new AuthResult(Status.OK, user, "");
        }
        return new AuthResult(Status.WRONG_CREDENTIALS, null, "Неверный Email или пароль.");
    }

    /**
     * Значение, введённое пользователем, перед записью в журнал: переводы строк и управляющие символы
     * заменяются, длина ограничивается. Защита от подделки записей журнала (CWE-117), найдено тестом S-05.
     */
    static String forLog(String value) {
        if (value == null) {
            return "null";
        }
        String s = value.replaceAll("\\p{Cntrl}", "?");
        return s.length() > 100 ? s.substring(0, 100) + "…" : s;
    }}
