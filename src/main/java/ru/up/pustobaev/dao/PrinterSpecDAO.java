package ru.up.pustobaev.dao;

import ru.up.pustobaev.model.PrinterSpec;

import java.util.List;

public class PrinterSpecDAO extends BaseDAO {

    public List<PrinterSpec> getAll() {
        return query("SELECT SpecID, Brand, ModelName, PrintSpeedMax FROM PrinterSpecs ORDER BY Brand, ModelName",
                NO_PARAMS,
                rs -> new PrinterSpec(rs.getInt("SpecID"), rs.getString("Brand"),
                        rs.getString("ModelName"), rs.getInt("PrintSpeedMax")),
                "Не удалось загрузить модели принтеров");
    }

    public void add(PrinterSpec p) {
        update("INSERT INTO PrinterSpecs (Brand, ModelName, PrintSpeedMax) VALUES (?, ?, ?)", ps -> {
            ps.setString(1, p.getBrand());
            ps.setString(2, p.getModelName());
            ps.setInt(3, p.getPrintSpeedMax());
        }, "Не удалось добавить модель принтера");
    }

    public void update(PrinterSpec p) {
        update("UPDATE PrinterSpecs SET Brand = ?, ModelName = ?, PrintSpeedMax = ? WHERE SpecID = ?", ps -> {
            ps.setString(1, p.getBrand());
            ps.setString(2, p.getModelName());
            ps.setInt(3, p.getPrintSpeedMax());
            ps.setInt(4, p.getSpecID());
        }, "Не удалось изменить модель принтера");
    }

    public void delete(int id) {
        update("DELETE FROM PrinterSpecs WHERE SpecID = ?", ps -> ps.setInt(1, id),
                "Не удалось удалить модель принтера");
    }
}
