package ru.up.pustobaev.api;

import java.util.List;
import java.util.Map;

/**
 * Источник данных для REST API. Интерфейс отделяет HTTP-слой от БД
 * (принцип инверсии зависимостей): в приложении используется DbApiDataSource,
 * в интеграционных тестах — тестовая реализация в памяти.
 */
public interface ApiDataSource {
    boolean isDatabaseAvailable();

    List<Map<String, Object>> approvedModels();

    Map<String, Object> stats();

    List<Map<String, Object>> jobsOfUser(int userId);

    /** @return ID созданного задания; при нарушении бизнес-правил — IllegalStateException */
    int startJob(int userId, int modelId, int printerId, int materialId);
}
