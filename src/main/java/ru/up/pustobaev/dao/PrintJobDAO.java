package ru.up.pustobaev.dao;

import ru.up.pustobaev.database.DatabaseConnection;
import ru.up.pustobaev.database.RetryPolicy;
import ru.up.pustobaev.model.PrintJob;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PrintJobDAO extends BaseDAO {

    private static final String BASE_SELECT = """
        SELECT pj.JobID, pj.UserID, pj.ModelID, pj.PrinterID, pj.MaterialID,
               pj.Progress, pj.JobStatus,
               to_char(pj.StartTime, 'YYYY-MM-DD HH24:MI:SS') AS StartTime,
               to_char(pj.EndTime,   'YYYY-MM-DD HH24:MI:SS') AS EndTime,
               u.FIO AS UserName,
               m.ModelName, m.WeightGrams,
               ps.Brand || ' ' || ps.ModelName AS PrinterName,
               um.MaterialType || ' (' || um.Color || ')' AS MaterialInfo
        FROM PrintJobs pj
        LEFT JOIN Users u ON pj.UserID = u.UserID
        LEFT JOIN Models m ON pj.ModelID = m.ModelID
        LEFT JOIN UserPrinters up ON pj.PrinterID = up.PrinterID
        LEFT JOIN PrinterSpecs ps ON up.SpecID = ps.SpecID
        LEFT JOIN UserMaterials um ON pj.MaterialID = um.MaterialID
        """;

    public List<PrintJob> getAll() {
        return query(BASE_SELECT + " ORDER BY pj.JobID DESC", NO_PARAMS, PrintJobDAO::map,
                "Не удалось загрузить задания печати");
    }

    public List<PrintJob> getByUser(int userId) {
        return query(BASE_SELECT + " WHERE pj.UserID = ? ORDER BY pj.JobID DESC", ps -> ps.setInt(1, userId),
                PrintJobDAO::map, "Не удалось загрузить задания печати");
    }

    private static PrintJob map(ResultSet rs) throws SQLException {
        PrintJob pj = new PrintJob();
        pj.setJobID(rs.getInt("JobID"));
        pj.setUserID(rs.getInt("UserID"));
        pj.setModelID(rs.getInt("ModelID"));
        pj.setPrinterID(rs.getInt("PrinterID"));
        pj.setMaterialID(rs.getInt("MaterialID"));
        pj.setProgress(rs.getInt("Progress"));
        pj.setJobStatus(rs.getString("JobStatus"));
        pj.setStartTime(rs.getString("StartTime"));
        pj.setEndTime(rs.getString("EndTime"));
        pj.setUserName(rs.getString("UserName"));
        pj.setModelName(rs.getString("ModelName"));
        pj.setPrinterName(rs.getString("PrinterName"));
        pj.setMaterialInfo(rs.getString("MaterialInfo"));
        pj.setWeightGrams(rs.getInt("WeightGrams"));
        return pj;
    }

    /**
     * Запуск печати одной транзакцией в БД: функция fn_startprintjob проверяет модель,
     * принадлежность принтера и катушки, статус принтера, остаток пластика,
     * создаёт задание, списывает пластик и занимает принтер. Возвращает ID задания.
     */
    public int startJob(int userId, int modelId, int printerId, int materialId) {
        String sql = "SELECT fn_startprintjob(?, ?, ?, ?)";
        try {
            // функция выполняется одной транзакцией: при взаимоблокировке сервер её откатывает,
            // поэтому повтор безопасен и не приводит к двойному списанию пластика
            return retry.execute("Запуск печати", () -> {
                try (Connection c = DatabaseConnection.getConnection();
                     PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setInt(1, userId);
                    ps.setInt(2, modelId);
                    ps.setInt(3, printerId);
                    ps.setInt(4, materialId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        int id = rs.getInt(1);
                        log.info("Запущена печать: JobID=" + id + ", UserID=" + userId + ", ModelID=" + modelId
                                + ", PrinterID=" + printerId + ", MaterialID=" + materialId);
                        return id;
                    }
                }
            }, RetryPolicy::isRolledBack);
        } catch (SQLException e) {
            throw fail("Не удалось запустить печать", sql, e);
        }
    }

    public void updateProgress(int jobId, int progress) {
        update("UPDATE PrintJobs SET Progress = ? WHERE JobID = ?", ps -> {
            ps.setInt(1, progress);
            ps.setInt(2, jobId);
        }, "Не удалось сохранить прогресс печати");
    }

    /**
     * Завершение/отмена задания и освобождение принтера в одной транзакции.
     * @param status Completed или Failed
     */
    public void finishJob(int jobId, int printerId, String status) {
        String sqlJob = "UPDATE PrintJobs SET JobStatus = ? WHERE JobID = ?";
        String sqlPrinter = "UPDATE UserPrinters SET PrinterStatus = 'Free' WHERE PrinterID = ?";
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement a = c.prepareStatement(sqlJob);
                 PreparedStatement b = c.prepareStatement(sqlPrinter)) {
                a.setString(1, status);
                a.setInt(2, jobId);
                a.executeUpdate();
                b.setInt(1, printerId);
                b.executeUpdate();
                c.commit();
                log.info("Задание JobID=" + jobId + " -> " + status + ", принтер " + printerId + " освобождён");
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw fail("Не удалось изменить статус задания", sqlJob, e);
        }
    }

    public void add(PrintJob pj) {
        update("INSERT INTO PrintJobs (UserID, ModelID, PrinterID, MaterialID, Progress, JobStatus) VALUES (?, ?, ?, ?, ?, ?)",
                ps -> {
                    ps.setInt(1, pj.getUserID());
                    ps.setInt(2, pj.getModelID());
                    ps.setInt(3, pj.getPrinterID());
                    ps.setInt(4, pj.getMaterialID());
                    ps.setInt(5, pj.getProgress());
                    ps.setString(6, pj.getJobStatus());
                }, "Не удалось добавить задание");
    }

    public void update(PrintJob pj) {
        update("UPDATE PrintJobs SET UserID = ?, ModelID = ?, PrinterID = ?, MaterialID = ?, Progress = ?, JobStatus = ?"
                + " WHERE JobID = ?", ps -> {
                    ps.setInt(1, pj.getUserID());
                    ps.setInt(2, pj.getModelID());
                    ps.setInt(3, pj.getPrinterID());
                    ps.setInt(4, pj.getMaterialID());
                    ps.setInt(5, pj.getProgress());
                    ps.setString(6, pj.getJobStatus());
                    ps.setInt(7, pj.getJobID());
                }, "Не удалось изменить задание");
    }

    public void delete(int id) {
        update("DELETE FROM PrintJobs WHERE JobID = ?", ps -> ps.setInt(1, id), "Не удалось удалить задание");
    }

    /** Топ моделей по количеству печатей: ModelID -> количество. */
    public Map<String, Long> topModels(int limit) {
        Map<String, Long> res = new LinkedHashMap<>();
        query("""
              SELECT m.ModelName, COUNT(*) AS cnt FROM PrintJobs pj JOIN Models m ON m.ModelID = pj.ModelID
              GROUP BY m.ModelName ORDER BY cnt DESC, m.ModelName LIMIT ?
              """, ps -> ps.setInt(1, limit), rs -> res.put(rs.getString(1), rs.getLong(2)),
                "Не удалось загрузить статистику");
        return res;
    }

    /** Сводная статистика для дашборда администратора и REST API. */
    public Map<String, Object> stats() {
        Map<String, Object> res = new LinkedHashMap<>();
        query("""
              SELECT (SELECT COUNT(*) FROM Users)                                         AS users,
                     (SELECT COUNT(*) FROM Models WHERE ModerationStatus = 'Approved')    AS models,
                     (SELECT COUNT(*) FROM Models WHERE ModerationStatus = 'Pending')     AS pending,
                     (SELECT COUNT(*) FROM UserPrinters)                                  AS printers,
                     (SELECT COUNT(*) FROM UserPrinters WHERE PrinterStatus = 'Printing') AS printing,
                     (SELECT COUNT(*) FROM PrintJobs)                                     AS jobs,
                     (SELECT COUNT(*) FROM PrintJobs WHERE JobStatus = 'Completed')       AS completed,
                     (SELECT COALESCE(SUM(m.WeightGrams), 0) FROM PrintJobs pj
                        JOIN Models m ON m.ModelID = pj.ModelID WHERE pj.JobStatus <> 'Failed') AS plasticused
              """, NO_PARAMS, rs -> {
                    for (String k : new String[]{"users", "models", "pending", "printers", "printing",
                            "jobs", "completed", "plasticused"}) {
                        res.put(k, rs.getLong(k));
                    }
                    return null;
                }, "Не удалось загрузить статистику");
        return res;
    }
}
