package ru.up.pustobaev.model;

/** Запись журнала аудита (только чтение). */
public class AuditEntry {
    private final int logId;
    private final String tableName;
    private final String action;
    private final String changedBy;
    private final String changeTime;
    private final String details;

    public AuditEntry(int logId, String tableName, String action, String changedBy, String changeTime, String details) {
        this.logId = logId;
        this.tableName = tableName;
        this.action = action;
        this.changedBy = changedBy;
        this.changeTime = changeTime;
        this.details = details;
    }

    public int getLogId() { return logId; }
    public String getTableName() { return tableName; }
    public String getAction() { return action; }
    public String getChangedBy() { return changedBy; }
    public String getChangeTime() { return changeTime; }
    public String getDetails() { return details; }
}
