package ru.up.pustobaev.dao;

import ru.up.pustobaev.model.Model3D;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;

public class Model3DDAO extends BaseDAO {

    private static final String BASE_SELECT = """
        SELECT m.ModelID, m.ModelName, m.VolumeCM3, m.WeightGrams,
               m.CategoryID, m.AuthorID, m.FilePath, m.ModerationStatus,
               c.CategoryName, u.FIO AS AuthorName
        FROM Models m
        LEFT JOIN Categories c ON m.CategoryID = c.CategoryID
        LEFT JOIN Users u ON m.AuthorID = u.UserID
        """;

    public List<Model3D> getAll() {
        return query(BASE_SELECT + " ORDER BY m.ModelName", NO_PARAMS, Model3DDAO::map,
                "Не удалось загрузить каталог моделей");
    }

    /** Только одобренные — для общего каталога и печати. */
    public List<Model3D> getApproved() {
        return query(BASE_SELECT + " WHERE m.ModerationStatus = 'Approved' ORDER BY m.ModelName", NO_PARAMS,
                Model3DDAO::map, "Не удалось загрузить каталог моделей");
    }

    /** Ожидающие проверки — для раздела администратора «Модерация». */
    public List<Model3D> getPending() {
        return query(BASE_SELECT + " WHERE m.ModerationStatus = 'Pending' ORDER BY m.CreatedAt", NO_PARAMS,
                Model3DDAO::map, "Не удалось загрузить заявки на модерацию");
    }

    /** Каталог для пользователя: одобренные + свои (в любом статусе). */
    public List<Model3D> getVisibleFor(int userId) {
        return query(BASE_SELECT + " WHERE m.ModerationStatus = 'Approved' OR m.AuthorID = ? ORDER BY m.ModelName",
                ps -> ps.setInt(1, userId), Model3DDAO::map, "Не удалось загрузить каталог моделей");
    }

    private static Model3D map(ResultSet rs) throws SQLException {
        Model3D m = new Model3D(rs.getInt("ModelID"), rs.getString("ModelName"),
                rs.getInt("VolumeCM3"), rs.getInt("WeightGrams"),
                rs.getInt("CategoryID"), rs.getInt("AuthorID"),
                rs.getString("CategoryName"), rs.getString("AuthorName"));
        m.setFilePath(rs.getString("FilePath"));
        m.setModerationStatus(rs.getString("ModerationStatus"));
        return m;
    }

    public void add(Model3D m) {
        String status = m.getModerationStatus() == null || m.getModerationStatus().isEmpty()
                ? "Pending" : m.getModerationStatus();
        update("INSERT INTO Models (ModelName, VolumeCM3, WeightGrams, CategoryID, AuthorID, FilePath, ModerationStatus)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?)", ps -> {
                    ps.setString(1, m.getModelName());
                    ps.setInt(2, m.getVolumeCM3());
                    ps.setInt(3, m.getWeightGrams());
                    ps.setInt(4, m.getCategoryID());
                    ps.setInt(5, m.getAuthorID());
                    if (m.getFilePath() == null) {
                        ps.setNull(6, Types.VARCHAR);
                    } else {
                        ps.setString(6, m.getFilePath());
                    }
                    ps.setString(7, status);
                }, "Не удалось добавить модель");
    }

    public void update(Model3D m) {
        update("UPDATE Models SET ModelName = ?, VolumeCM3 = ?, WeightGrams = ?, CategoryID = ?, AuthorID = ?,"
                + " FilePath = ? WHERE ModelID = ?", ps -> {
                    ps.setString(1, m.getModelName());
                    ps.setInt(2, m.getVolumeCM3());
                    ps.setInt(3, m.getWeightGrams());
                    ps.setInt(4, m.getCategoryID());
                    ps.setInt(5, m.getAuthorID());
                    ps.setString(6, m.getFilePath());
                    ps.setInt(7, m.getModelID());
                }, "Не удалось изменить модель");
    }

    public void setStatus(int modelId, String status) {
        update("UPDATE Models SET ModerationStatus = ? WHERE ModelID = ?", ps -> {
            ps.setString(1, status);
            ps.setInt(2, modelId);
        }, "Не удалось изменить статус модерации");
    }

    public void delete(int id) {
        update("DELETE FROM Models WHERE ModelID = ?", ps -> ps.setInt(1, id),
                "Не удалось удалить модель (возможно, по ней есть задания печати)");
    }
}
