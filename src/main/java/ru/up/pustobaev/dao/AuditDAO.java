package ru.up.pustobaev.dao;

import ru.up.pustobaev.model.AuditEntry;

import java.util.List;

/** Чтение журнала аудита (раздел администратора «Безопасность»). */
public class AuditDAO extends BaseDAO {

    public List<AuditEntry> getRecent(int limit) {
        return query("""
                SELECT LogID, TableName, Action, ChangedBy,
                       to_char(ChangeTime, 'YYYY-MM-DD HH24:MI:SS') AS ChangeTime, Details
                FROM AuditLog ORDER BY LogID DESC LIMIT ?
                """, ps -> ps.setInt(1, limit),
                rs -> new AuditEntry(rs.getInt("LogID"), rs.getString("TableName"), rs.getString("Action"),
                        rs.getString("ChangedBy"), rs.getString("ChangeTime"), rs.getString("Details")),
                "Не удалось загрузить журнал аудита");
    }
}
