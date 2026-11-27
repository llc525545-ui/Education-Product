package ru.up.pustobaev.dao;

import org.mindrot.jbcrypt.BCrypt;
import ru.up.pustobaev.database.DatabaseConnection;
import ru.up.pustobaev.model.AuthUser;
import ru.up.pustobaev.model.User;
import ru.up.pustobaev.service.TokenHasher;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class UserDAO extends BaseDAO {

    /** Данные учётной записи, необходимые для входа. */
    public record LoginRecord(int userId, String fio, String email, String role, String passwordHash,
                              String state, String lockedUntil) {
        public AuthUser toAuthUser() {
            return new AuthUser(userId, fio, email, role);
        }
    }

    public LoginRecord findForLogin(String email) {
        return queryOne("""
                SELECT UserID, FIO, Email, Role, PasswordHash, fn_account_state(Email) AS State,
                       to_char(LockedUntil, 'HH24:MI') AS LockedUntil
                FROM Users WHERE lower(Email) = lower(?)
                """, ps -> ps.setString(1, email),
                rs -> new LoginRecord(rs.getInt("UserID"), rs.getString("FIO"), rs.getString("Email"),
                        rs.getString("Role"), rs.getString("PasswordHash"), rs.getString("State"),
                        rs.getString("LockedUntil")),
                "Не удалось проверить учётную запись");
    }

    /** Регистрирует попытку входа; триггер trg_login_attempt блокирует учётную запись при подборе пароля. */
    public void registerLoginAttempt(String email, boolean success) {
        update("INSERT INTO LoginAttempts (Email, Success) VALUES (?, ?)", ps -> {
            ps.setString(1, email);
            ps.setBoolean(2, success);
        }, "Не удалось записать попытку входа");
    }

    /** В БД хранится не сам токен «Запомнить меня», а его SHA-256. */
    public void saveRememberToken(int userId, String token) {
        update("UPDATE Users SET RememberToken = ? WHERE UserID = ?", ps -> {
            ps.setString(1, TokenHasher.sha256(token));
            ps.setInt(2, userId);
        }, "Не удалось сохранить токен входа");
    }

    public AuthUser findByToken(int userId, String token) {
        return queryOne("""
                SELECT UserID, FIO, Email, Role FROM Users
                WHERE UserID = ? AND RememberToken = ? AND NOT IsBlocked
                  AND (LockedUntil IS NULL OR LockedUntil < now())
                """, ps -> {
                    ps.setInt(1, userId);
                    ps.setString(2, TokenHasher.sha256(token));
                },
                rs -> new AuthUser(rs.getInt("UserID"), rs.getString("FIO"), rs.getString("Email"), rs.getString("Role")),
                "Не удалось проверить сохранённый вход");
    }

    public void clearRememberToken(int userId) {
        update("UPDATE Users SET RememberToken = NULL WHERE UserID = ?", ps -> ps.setInt(1, userId),
                "Не удалось удалить токен входа");
    }

    public List<User> getAll() {
        return query("""
                SELECT UserID, FIO, Email, Phone, Role, IsBlocked, FailedAttempts,
                       to_char(RegistrationDate, 'YYYY-MM-DD HH24:MI') AS RegDate,
                       fn_account_state(Email) AS State
                FROM Users ORDER BY UserID
                """, NO_PARAMS, UserDAO::mapUser, "Не удалось загрузить пользователей");
    }

    private static User mapUser(ResultSet rs) throws SQLException {
        User u = new User(rs.getInt("UserID"), rs.getString("FIO"), rs.getString("Email"),
                rs.getString("Phone"), rs.getString("RegDate"));
        u.setRole(rs.getString("Role"));
        u.setAccountState(rs.getString("State"));
        u.setFailedAttempts(rs.getInt("FailedAttempts"));
        return u;
    }

    public boolean existsByEmail(String email) {
        Integer n = queryOne("SELECT COUNT(*) FROM Users WHERE lower(Email) = lower(?)",
                ps -> ps.setString(1, email), rs -> rs.getInt(1), "Не удалось проверить Email");
        return n != null && n > 0;
    }

    /** Добавление пользователя; пароль хэшируется BCrypt. Поле passwordHash модели содержит пароль в открытом виде. */
    public void add(User u) {
        String hash = BCrypt.hashpw(u.getPasswordHash(), BCrypt.gensalt());
        String role = u.getRole() == null ? "User" : u.getRole();
        update("INSERT INTO Users (FIO, Email, Phone, PasswordHash, Role) VALUES (?, ?, ?, ?, ?)", ps -> {
            ps.setString(1, u.getFio());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPhone());
            ps.setString(4, hash);
            ps.setString(5, role);
        }, "Не удалось добавить пользователя");
        log.info("Добавлен пользователь " + u.getEmail() + " с ролью " + role);
    }

    public void update(User u) {
        update("UPDATE Users SET FIO = ?, Email = ?, Phone = ?, Role = ? WHERE UserID = ?", ps -> {
            ps.setString(1, u.getFio());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPhone());
            ps.setString(4, u.getRole() == null ? "User" : u.getRole());
            ps.setInt(5, u.getUserID());
        }, "Не удалось изменить пользователя");
    }

    public void delete(int id) {
        update("DELETE FROM Users WHERE UserID = ?", ps -> ps.setInt(1, id),
                "Нельзя удалить пользователя: у него есть задания на печать");
    }

    /** Разблокировка администратором (процедура usp_unlockuser пишет запись в AuditLog). */
    public void unlock(int userId) {
        String sql = "CALL usp_unlockuser(?)";
        try (Connection c = DatabaseConnection.getConnection();
             CallableStatement cs = c.prepareCall(sql)) {
            cs.setInt(1, userId);
            cs.execute();
            log.info("Пользователь UserID=" + userId + " разблокирован администратором");
        } catch (SQLException e) {
            throw fail("Не удалось разблокировать пользователя", sql, e);
        }
    }

    public void block(int userId) {
        update("UPDATE Users SET IsBlocked = TRUE, RememberToken = NULL WHERE UserID = ?", ps -> ps.setInt(1, userId),
                "Не удалось заблокировать пользователя");
        update("INSERT INTO AuditLog (TableName, Action, ChangedBy, Details) VALUES ('Users', 'BLOCK', current_user, ?)",
                ps -> ps.setString(1, "Заблокирован администратором UserID=" + userId), "Не удалось записать аудит");
    }
}
