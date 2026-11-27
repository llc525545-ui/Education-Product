package ru.up.pustobaev.dao;

import ru.up.pustobaev.model.UserPrinter;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class UserPrinterDAO extends BaseDAO {

    private static final String BASE_SELECT = """
        SELECT up.PrinterID, up.SpecID, up.OwnerID, up.PrinterStatus,
               ps.Brand || ' ' || ps.ModelName AS SpecName,
               ps.PrintSpeedMax,
               u.FIO AS OwnerName
        FROM UserPrinters up
        LEFT JOIN PrinterSpecs ps ON up.SpecID = ps.SpecID
        LEFT JOIN Users u ON up.OwnerID = u.UserID
        """;

    public List<UserPrinter> getAll() {
        return query(BASE_SELECT + " ORDER BY up.PrinterID", NO_PARAMS, UserPrinterDAO::map,
                "Не удалось загрузить принтеры");
    }

    /** Принтеры одного владельца — фильтрация на стороне БД, а не в памяти. */
    public List<UserPrinter> getByOwner(int ownerId) {
        return query(BASE_SELECT + " WHERE up.OwnerID = ? ORDER BY up.PrinterID",
                ps -> ps.setInt(1, ownerId), UserPrinterDAO::map, "Не удалось загрузить принтеры");
    }

    private static UserPrinter map(ResultSet rs) throws SQLException {
        UserPrinter p = new UserPrinter(rs.getInt("PrinterID"), rs.getInt("SpecID"), rs.getInt("OwnerID"),
                rs.getString("PrinterStatus"), rs.getString("SpecName"), rs.getString("OwnerName"));
        p.setPrintSpeedMax(rs.getInt("PrintSpeedMax"));
        return p;
    }

    public void add(UserPrinter p) {
        update("INSERT INTO UserPrinters (SpecID, OwnerID, PrinterStatus) VALUES (?, ?, ?)", ps -> {
            ps.setInt(1, p.getSpecID());
            ps.setInt(2, p.getOwnerID());
            ps.setString(3, p.getPrinterStatus());
        }, "Не удалось добавить принтер");
    }

    public void update(UserPrinter p) {
        update("UPDATE UserPrinters SET SpecID = ?, OwnerID = ?, PrinterStatus = ? WHERE PrinterID = ?", ps -> {
            ps.setInt(1, p.getSpecID());
            ps.setInt(2, p.getOwnerID());
            ps.setString(3, p.getPrinterStatus());
            ps.setInt(4, p.getPrinterID());
        }, "Не удалось изменить принтер");
    }

    public void updateStatus(int printerId, String status) {
        update("UPDATE UserPrinters SET PrinterStatus = ? WHERE PrinterID = ?", ps -> {
            ps.setString(1, status);
            ps.setInt(2, printerId);
        }, "Не удалось изменить статус принтера");
    }

    public void delete(int id) {
        update("DELETE FROM UserPrinters WHERE PrinterID = ?", ps -> ps.setInt(1, id),
                "Не удалось удалить принтер (возможно, по нему есть задания печати)");
    }
}
