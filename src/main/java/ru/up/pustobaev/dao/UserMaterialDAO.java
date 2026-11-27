package ru.up.pustobaev.dao;

import ru.up.pustobaev.model.UserMaterial;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class UserMaterialDAO extends BaseDAO {

    private static final String BASE_SELECT = """
        SELECT um.MaterialID, um.OwnerID, um.MaterialType, um.Color, um.RemainingGrams,
               u.FIO AS OwnerName
        FROM UserMaterials um
        LEFT JOIN Users u ON um.OwnerID = u.UserID
        """;

    public List<UserMaterial> getAll() {
        return query(BASE_SELECT + " ORDER BY um.MaterialID", NO_PARAMS, UserMaterialDAO::map,
                "Не удалось загрузить материалы");
    }

    public List<UserMaterial> getByOwner(int ownerId) {
        return query(BASE_SELECT + " WHERE um.OwnerID = ? ORDER BY um.MaterialID",
                ps -> ps.setInt(1, ownerId), UserMaterialDAO::map, "Не удалось загрузить материалы");
    }

    private static UserMaterial map(ResultSet rs) throws SQLException {
        return new UserMaterial(rs.getInt("MaterialID"), rs.getInt("OwnerID"), rs.getString("MaterialType"),
                rs.getString("Color"), rs.getInt("RemainingGrams"), rs.getString("OwnerName"));
    }

    public void add(UserMaterial m) {
        update("INSERT INTO UserMaterials (OwnerID, MaterialType, Color, RemainingGrams) VALUES (?, ?, ?, ?)", ps -> {
            ps.setInt(1, m.getOwnerID());
            ps.setString(2, m.getMaterialType());
            ps.setString(3, m.getColor());
            ps.setInt(4, m.getRemainingGrams());
        }, "Не удалось добавить катушку");
    }

    public void update(UserMaterial m) {
        update("UPDATE UserMaterials SET OwnerID = ?, MaterialType = ?, Color = ?, RemainingGrams = ? WHERE MaterialID = ?",
                ps -> {
                    ps.setInt(1, m.getOwnerID());
                    ps.setString(2, m.getMaterialType());
                    ps.setString(3, m.getColor());
                    ps.setInt(4, m.getRemainingGrams());
                    ps.setInt(5, m.getMaterialID());
                }, "Не удалось изменить катушку");
    }

    public void delete(int id) {
        update("DELETE FROM UserMaterials WHERE MaterialID = ?", ps -> ps.setInt(1, id),
                "Не удалось удалить катушку (возможно, она использована в заданиях печати)");
    }
}
