package ru.up.pustobaev.api;

import ru.up.pustobaev.dao.Model3DDAO;
import ru.up.pustobaev.dao.PrintJobDAO;
import ru.up.pustobaev.database.DatabaseConnection;
import ru.up.pustobaev.exception.DataAccessException;
import ru.up.pustobaev.model.Model3D;
import ru.up.pustobaev.model.PrintJob;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Реализация источника данных API поверх DAO-слоя (прямой вызов модулей). */
public class DbApiDataSource implements ApiDataSource {
    private final Model3DDAO modelDAO = new Model3DDAO();
    private final PrintJobDAO jobDAO = new PrintJobDAO();

    @Override
    public boolean isDatabaseAvailable() {
        return DatabaseConnection.isAvailable();
    }

    @Override
    public List<Map<String, Object>> approvedModels() {
        return modelDAO.getApproved().stream().map(DbApiDataSource::toMap).collect(Collectors.toList());
    }

    @Override
    public Map<String, Object> stats() {
        return jobDAO.stats();
    }

    @Override
    public List<Map<String, Object>> jobsOfUser(int userId) {
        return jobDAO.getByUser(userId).stream().map(DbApiDataSource::toMap).collect(Collectors.toList());
    }

    @Override
    public int startJob(int userId, int modelId, int printerId, int materialId) {
        try {
            return jobDAO.startJob(userId, modelId, printerId, materialId);
        } catch (DataAccessException e) {
            throw new IllegalStateException(e.getUserMessage(), e);
        }
    }

    static Map<String, Object> toMap(Model3D m) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", m.getModelID());
        r.put("name", m.getModelName());
        r.put("category", m.getCategoryName());
        r.put("weightGrams", m.getWeightGrams());
        r.put("volumeCm3", m.getVolumeCM3());
        r.put("author", m.getAuthorName());
        return r;
    }

    static Map<String, Object> toMap(PrintJob j) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", j.getJobID());
        r.put("model", j.getModelName());
        r.put("printer", j.getPrinterName());
        r.put("material", j.getMaterialInfo());
        r.put("progress", j.getProgress());
        r.put("status", j.getJobStatus());
        r.put("startTime", j.getStartTime());
        r.put("endTime", j.getEndTime());
        return r;
    }
}
