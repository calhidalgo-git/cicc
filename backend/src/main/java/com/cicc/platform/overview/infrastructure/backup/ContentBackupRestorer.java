package com.cicc.platform.overview.infrastructure.backup;

import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * Restores a content backup made by {@link ContentBackupExporter}.
 * <ul>
 *     <li>Only on a database without progress or attempts: the data of the people is never
 *     overwritten (principle 2). In practice, a new installation.</li>
 *     <li>The content (resources, paths, lessons, menu theory, assessments and questions) is
 *     replaced by the one of the backup, with the same ids, so the references between tables
 *     stay right. That includes the official courses and the empty pages created at start-up.</li>
 *     <li>People go by username. Every person with progress or attempts must already have an
 *     account; otherwise nothing is restored. In the audit and in the menu theory a missing
 *     person stays empty, as if the account had been deleted.</li>
 *     <li>The audit of the backup is added to the one of the database, with new ids.</li>
 *     <li>All or nothing, in one transaction.</li>
 * </ul>
 * The attachments of the resource versions are not in the backup: copy {@code private_storage/}
 * apart, as the full backup of the server does (T10).
 */
@Component
@Slf4j
public class ContentBackupRestorer {
    /** Content tables, replaced by the backup. In the order of the backup: parents first. */
    static final List<String> CONTENT_TABLES = List.of(
            "resources", "resource_versions", "learning_paths", "lessons", "section_pages", "section_blocks",
            "assessments", "questions");

    /** Data of the people: the database must not have any. */
    static final List<String> PERSON_TABLES = List.of("progress_records", "attempts");

    static final String AUDIT_TABLE = "audit_records";

    /**
     * Order to insert, parents before the tables that point to them. The file keeps the order of
     * Django, where resources come before the paths they may open.
     */
    private static final List<String> DEPENDENCY_ORDER = List.of(
            "learning_paths", "lessons", "resources", "resource_versions", "section_pages", "section_blocks",
            "assessments", "questions", "progress_records", "attempts", "audit_records", "secrets", "private_assets");

    /** The audit table: it is added to, never replaced. */
    public static final String AUDIT = AUDIT_TABLE;

    /**
     * @return the content tables, parents first
     */
    public static List<String> contentTables() {
        return CONTENT_TABLES;
    }

    /** Username columns of the backup and the id column they become. */
    private static final Map<String, String> USERNAME_COLUMNS = Map.of(
            "username", "user_id",
            "updated_by_username", "updated_by_user_id");

    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    public ContentBackupRestorer(JdbcTemplate jdbcTemplate, PlatformTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /**
     * Restores the backup.
     *
     * @param content the JSON of the backup
     * @return rows restored per table
     * @throws InvalidBackupException when the file is not a valid backup, or names people that do not exist
     * @throws TargetNotEmptyException when the database already has progress or attempts
     */
    public Map<String, Integer> restore(InputStream content) {
        var tables = readTables(content, "cicc-content-backup", ContentBackupExporter.TABLES);
        return replace(tables, ContentBackupExporter.TABLES, CONTENT_TABLES, () -> { });
    }

    /**
     * Replaces the given tables with the rows of a backup or of a migration bundle, in one
     * transaction. Only on a database without progress or attempts.
     *
     * @param tables rows per table, with people by username
     * @param order tables to insert, parents first
     * @param replaced tables whose current rows are deleted first, parents first
     * @param beforeInsert runs inside the transaction before anything is deleted, for example to
     *                     create the accounts of a migration
     * @return rows inserted per table
     */
    public Map<String, Integer> replace(Map<String, List<Map<String, Object>>> tables, List<String> order,
                                        List<String> replaced, Runnable beforeInsert) {
        for (var table : PERSON_TABLES) {
            var count = jdbcTemplate.queryForObject("select count(*) from " + table, Integer.class);
            if (count != null && count > 0) {
                throw new TargetNotEmptyException();
            }
        }
        var insertOrder = byDependency(order);
        var deleteOrder = byDependency(replaced).reversed();
        try {
            return transactionTemplate.execute(status -> {
                beforeInsert.run();
                var userIds = new HashMap<String, Long>();
                jdbcTemplate.query("select id, username from users", row -> {
                    userIds.put(row.getString("username"), row.getLong("id"));
                });
                var missing = new TreeSet<String>();
                for (var table : PERSON_TABLES) {
                    for (var row : tables.getOrDefault(table, List.of())) {
                        var username = row.get("username");
                        if (username == null || !userIds.containsKey(username.toString())) {
                            missing.add(String.valueOf(username));
                        }
                    }
                }
                if (!missing.isEmpty()) {
                    throw new InvalidBackupException("Faltan estas cuentas, créalas antes de restaurar: " + String.join(", ", missing));
                }
                for (var table : deleteOrder) {
                    jdbcTemplate.update("delete from " + table);
                }
                var restored = new LinkedHashMap<String, Integer>();
                for (var table : insertOrder) {
                    var keepIds = !AUDIT_TABLE.equals(table);
                    restored.put(table, insertRows(table, tables.getOrDefault(table, List.of()), userIds, keepIds));
                    if (keepIds) {
                        restartIdentity(table);
                    }
                }
                return restored;
            });
        } catch (DataAccessException e) {
            log.warn("Backup not restored: {}", e.getMostSpecificCause().getMessage());
            throw new InvalidBackupException("Los datos del respaldo no caben en la base: " + e.getMostSpecificCause().getMessage());
        }
    }

    private static List<String> byDependency(List<String> tables) {
        return tables.stream()
                .sorted(Comparator.comparingInt(table -> {
                    var index = DEPENDENCY_ORDER.indexOf(table);
                    return index < 0 ? DEPENDENCY_ORDER.size() : index;
                }))
                .toList();
    }

    /**
     * Reads and checks a JSON file with {@code format}, {@code version} 1 and {@code tables}.
     *
     * @param content the JSON
     * @param format the expected format
     * @param names the tables it must have
     * @return rows per table, with lower-case column names
     */
    public Map<String, List<Map<String, Object>>> readTables(InputStream content, String format, List<String> names) {
        return tablesOf(readJson(content), format, names);
    }

    /**
     * Reads a JSON object.
     *
     * @param content the JSON
     * @return the object
     */
    public Map<String, Object> readJson(InputStream content) {
        try {
            return jsonMapper.readValue(content, Map.class);
        } catch (JacksonException e) {
            throw new InvalidBackupException("El archivo no es un JSON válido.");
        }
    }

    /**
     * The tables of an object already read, after checking its format.
     *
     * @param backup the object
     * @param format the expected format
     * @param names the tables it must have
     * @return rows per table, with lower-case column names
     */
    public Map<String, List<Map<String, Object>>> tablesOf(Map<String, Object> backup, String format, List<String> names) {
        if (!format.equals(backup.get("format")) || !Integer.valueOf(1).equals(backup.get("version"))) {
            throw new InvalidBackupException(
                    "El archivo no es un %s de CICC (formato %s, versión 1).".formatted(
                            "cicc-content-backup".equals(format) ? "respaldo de contenido" : "paquete de migración", format));
        }
        if (!(backup.get("tables") instanceof Map<?, ?> rawTables)) {
            throw new InvalidBackupException("Al respaldo le falta «tables».");
        }
        var tables = new LinkedHashMap<String, List<Map<String, Object>>>();
        for (var table : names) {
            if (!(rawTables.get(table) instanceof List<?> rows)) {
                throw new InvalidBackupException("Al respaldo le falta la tabla " + table + ".");
            }
            var typed = new ArrayList<Map<String, Object>>();
            for (var row : rows) {
                if (!(row instanceof Map<?, ?> map)) {
                    throw new InvalidBackupException("La tabla " + table + " tiene una fila que no es un objeto.");
                }
                var copy = new LinkedHashMap<String, Object>();
                map.forEach((key, value) -> copy.put(String.valueOf(key).toLowerCase(Locale.ROOT), value));
                typed.add(copy);
            }
            tables.put(table, typed);
        }
        return tables;
    }

    private int insertRows(String table, List<Map<String, Object>> rows, Map<String, Long> userIds, boolean keepIds) {
        if (rows.isEmpty()) {
            return 0;
        }
        var columnTypes = columnTypes(table);
        int count = 0;
        for (var row : rows) {
            var columns = new ArrayList<String>();
            var values = new ArrayList<Object>();
            for (var entry : row.entrySet()) {
                var column = entry.getKey();
                Object value = entry.getValue();
                if (USERNAME_COLUMNS.containsKey(column)) {
                    value = value == null ? null : userIds.get(value.toString());
                    column = USERNAME_COLUMNS.get(column);
                }
                if (!columnTypes.containsKey(column) || ("id".equals(column) && !keepIds)) {
                    continue;
                }
                columns.add(column);
                values.add(convert(table, column, value, columnTypes.get(column)));
            }
            var placeholders = String.join(", ", columns.stream().map(column -> "?").toList());
            jdbcTemplate.update("insert into %s (%s) values (%s)".formatted(table, String.join(", ", columns), placeholders),
                    values.toArray());
            count++;
        }
        return count;
    }

    private Map<String, Integer> columnTypes(String table) {
        return jdbcTemplate.query("select * from " + table + " where 1 = 0", resultSet -> {
            var metadata = resultSet.getMetaData();
            var types = new HashMap<String, Integer>();
            for (int i = 1; i <= metadata.getColumnCount(); i++) {
                types.put(metadata.getColumnLabel(i).toLowerCase(Locale.ROOT), metadata.getColumnType(i));
            }
            return types;
        });
    }

    /** The next ids continue after the restored ones. Works in PostgreSQL and in H2. */
    private void restartIdentity(String table) {
        var max = jdbcTemplate.queryForObject("select coalesce(max(id), 0) from " + table, Long.class);
        jdbcTemplate.execute("alter table %s alter column id restart with %d".formatted(table, (max == null ? 0 : max) + 1));
    }

    private Object convert(String table, String column, Object value, int sqlType) {
        if (value == null) {
            return null;
        }
        try {
            return switch (sqlType) {
                case Types.BIGINT -> value instanceof Number number ? number.longValue() : Long.parseLong(value.toString());
                case Types.INTEGER, Types.SMALLINT, Types.TINYINT ->
                        value instanceof Number number ? number.intValue() : Integer.parseInt(value.toString());
                case Types.BOOLEAN, Types.BIT -> value instanceof Boolean flag ? flag : Boolean.parseBoolean(value.toString());
                case Types.DOUBLE, Types.FLOAT, Types.REAL, Types.NUMERIC, Types.DECIMAL ->
                        value instanceof Number number ? number.doubleValue() : Double.parseDouble(value.toString());
                case Types.TIMESTAMP -> Timestamp.from(instant(value));
                case Types.TIMESTAMP_WITH_TIMEZONE -> instant(value).atOffset(ZoneOffset.UTC);
                default -> value instanceof Map<?, ?> || value instanceof List<?>
                        ? jsonMapper.writeValueAsString(value)
                        : value.toString();
            };
        } catch (RuntimeException e) {
            throw new InvalidBackupException("Valor no válido en %s.%s: %s".formatted(table, column, value));
        }
    }

    private static Instant instant(Object value) {
        if (value instanceof Number number) {
            return Instant.ofEpochMilli(number.longValue());
        }
        var text = value.toString().strip();
        try {
            return OffsetDateTime.parse(text).toInstant();
        } catch (DateTimeParseException ignored) {
            // Not an offset date-time; try the next format.
        }
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException ignored) {
            // Not an instant; try a local date-time.
        }
        return LocalDateTime.parse(text.replace(' ', 'T')).toInstant(ZoneOffset.UTC);
    }

    /** The file is not a valid backup, or it cannot be restored as it is. */
    public static class InvalidBackupException extends RuntimeException {
        public InvalidBackupException(String message) {
            super(message);
        }
    }

    /** The database already has progress or attempts. */
    public static class TargetNotEmptyException extends RuntimeException {
        public TargetNotEmptyException() {
            super("La base ya tiene avance o intentos: el respaldo solo se restaura en una instalación nueva.");
        }
    }

    /**
     * Reads the backup from the given stream and closes it.
     */
    public Map<String, Integer> restore(byte[] content) {
        try (var stream = new java.io.ByteArrayInputStream(content)) {
            return restore((InputStream) stream);
        } catch (IOException e) {
            throw new InvalidBackupException("No se pudo leer el archivo.");
        }
    }
}
