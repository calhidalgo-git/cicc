package com.cicc.platform.overview.infrastructure.backup;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Content backup, like backup_json() in Django: every table of content and progress, each one
 * after the tables it points to, ordered by id. People are written by username instead of id,
 * because the id can be another one where the backup is restored. Passwords, protected data and
 * encrypted attachments are never included.
 * <p>
 *     It reads the tables directly in one read-only transaction: a backup is a copy of the stored
 *     data, not a view of the domain.
 * </p>
 */
@Component
public class ContentBackupExporter {
    /** Same order as BACKUP_MODELS in hub/views/management.py. */
    public static final List<String> TABLES = List.of(
            "resources", "resource_versions", "learning_paths", "lessons", "section_pages", "section_blocks",
            "assessments", "questions", "progress_records", "attempts", "audit_records");

    /** Columns that point to a person; they become a column with the username. */
    private static final Map<String, String> USER_COLUMNS = Map.of(
            "user_id", "username",
            "updated_by_user_id", "updated_by_username");

    private final JdbcTemplate jdbcTemplate;

    public ContentBackupExporter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> export() {
        var usernames = new HashMap<Long, String>();
        jdbcTemplate.query("select id, username from users", row -> {
            usernames.put(row.getLong("id"), row.getString("username"));
        });
        var backup = new LinkedHashMap<String, Object>();
        backup.put("format", "cicc-content-backup");
        backup.put("version", 1);
        backup.put("exportedAt", Instant.now().toString());
        var tables = new LinkedHashMap<String, Object>();
        for (var table : TABLES) {
            var rows = jdbcTemplate.queryForList("select * from " + table + " order by id");
            tables.put(table, rows.stream().map(row -> withUsernames(row, usernames)).toList());
        }
        backup.put("tables", tables);
        return backup;
    }

    private static Map<String, Object> withUsernames(Map<String, Object> row, Map<Long, String> usernames) {
        var result = new LinkedHashMap<String, Object>();
        row.forEach((column, value) -> {
            var name = column.toLowerCase();
            if (USER_COLUMNS.containsKey(name)) {
                result.put(USER_COLUMNS.get(name), value == null ? null : usernames.get(((Number) value).longValue()));
            } else {
                result.put(name, value);
            }
        });
        return result;
    }
}
