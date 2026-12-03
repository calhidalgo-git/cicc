package com.cicc.platform.overview.infrastructure.migration;

import com.cicc.platform.iam.application.commandservices.RoleCommandService;
import com.cicc.platform.iam.domain.model.commands.SeedRolesCommand;
import com.cicc.platform.overview.infrastructure.backup.ContentBackupExporter;
import com.cicc.platform.overview.infrastructure.backup.ContentBackupRestorer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Phase 5 of the migration: loads the bundle written by {@code manage.py export_migration}.
 * <ul>
 *     <li>Only on a database without progress or attempts (a new installation).</li>
 *     <li>The accounts that do not exist are created with their password of Django, which the
 *     API accepts and saves again with BCrypt at the first sign-in. Existing accounts are kept.</li>
 *     <li>The content, progress, attempts, protected data and encrypted images are replaced,
 *     with the same ids, so the marks {@code ⟦secreto:N⟧} and {@code /privado/<sha256>/} keep
 *     working. The audit is added.</li>
 *     <li>The files are copied into {@code cicc.storage.dir}, without overwriting any.</li>
 *     <li>At the end the counts of both databases are compared.</li>
 * </ul>
 */
@Component
@Slf4j
public class DjangoBundleImporter {
    static final String FORMAT = "cicc-migration";
    static final List<String> VAULT_TABLES = List.of("secrets", "private_assets");

    private final ContentBackupRestorer restorer;
    private final JdbcTemplate jdbcTemplate;
    private final Path storage;
    private final RoleCommandService roleCommandService;

    public DjangoBundleImporter(ContentBackupRestorer restorer, JdbcTemplate jdbcTemplate,
                                @Value("${cicc.storage.dir}") String storage, RoleCommandService roleCommandService) {
        this.restorer = restorer;
        this.roleCommandService = roleCommandService;
        this.jdbcTemplate = jdbcTemplate;
        this.storage = Path.of(storage).toAbsolutePath().normalize();
    }

    /**
     * Imports a bundle folder.
     *
     * @param folder the folder with {@code bundle.json} and {@code files/}
     * @return what was imported and the comparison of the counts
     */
    public Report importBundle(Path folder) {
        var bundleFile = folder.resolve("bundle.json");
        if (!Files.isRegularFile(bundleFile)) {
            throw new ContentBackupRestorer.InvalidBackupException("No existe " + bundleFile);
        }
        Map<String, Object> bundle;
        try (var stream = Files.newInputStream(bundleFile)) {
            bundle = restorer.readJson(stream);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        var order = new ArrayList<>(ContentBackupExporter.TABLES);
        order.addAll(VAULT_TABLES);
        var tables = restorer.tablesOf(bundle, FORMAT, order);
        var replaced = new ArrayList<>(ContentBackupRestorer.contentTables());
        replaced.addAll(VAULT_TABLES);
        var users = bundle.get("users") instanceof List<?> list ? list : List.of();
        var created = new ArrayList<String>();
        var kept = new ArrayList<String>();
        var inserted = restorer.replace(tables, order, replaced, () -> createUsers(users, created, kept));
        var copied = copyFiles(folder.resolve("files"));
        var expected = bundle.get("counts") instanceof Map<?, ?> counts ? counts : Map.of();
        return new Report(created, kept, inserted, copied, compare(expected));
    }

    private void createUsers(List<?> users, List<String> created, List<String> kept) {
        // The roles are seeded when the application is ready, after this import runs.
        roleCommandService.handle(new SeedRolesCommand());
        var roleIds = new HashMap<String, Long>();
        jdbcTemplate.query("select id, name from roles", row -> {
            roleIds.put(row.getString("name"), row.getLong("id"));
        });
        for (var raw : users) {
            if (!(raw instanceof Map<?, ?> user)) {
                continue;
            }
            var username = String.valueOf(user.get("username"));
            var exists = jdbcTemplate.queryForObject("select count(*) from users where username = ?", Integer.class, username);
            if (exists != null && exists > 0) {
                kept.add(username);
                continue;
            }
            var joined = timestamp(user.get("created_at"));
            jdbcTemplate.update(
                    "insert into users (username, password, full_name, active, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                    username, String.valueOf(user.get("password")), user.get("full_name") == null ? "" : String.valueOf(user.get("full_name")),
                    Boolean.TRUE.equals(user.get("active")), joined, joined);
            var id = jdbcTemplate.queryForObject("select id from users where username = ?", Long.class, username);
            var roles = user.get("roles") instanceof List<?> list ? list : List.of("ROLE_PARTICIPANT");
            for (var role : roles) {
                var roleId = roleIds.get(String.valueOf(role));
                if (roleId == null) {
                    throw new ContentBackupRestorer.InvalidBackupException("Rol desconocido: " + role);
                }
                jdbcTemplate.update("insert into user_roles (user_id, role_id) values (?, ?)", id, roleId);
            }
            created.add(username);
        }
    }

    private int copyFiles(Path files) {
        if (!Files.isDirectory(files)) {
            return 0;
        }
        var copied = new int[]{0};
        try (var walk = Files.walk(files)) {
            walk.filter(Files::isRegularFile).forEach(source -> {
                var target = storage.resolve(files.relativize(source).toString()).normalize();
                if (!target.startsWith(storage) || Files.exists(target)) {
                    return;
                }
                try {
                    Files.createDirectories(target.getParent());
                    Files.copy(source, target);
                    copied[0]++;
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return copied[0];
    }

    /**
     * Counts of the bundle against the database. The audit and the accounts may have more rows
     * here (the audit is added, and the administrator of the new installation may not be in
     * Django); every other table must have the same number.
     */
    private Map<String, Comparison> compare(Map<?, ?> expected) {
        var result = new LinkedHashMap<String, Comparison>();
        expected.forEach((name, value) -> {
            var table = String.valueOf(name);
            var actual = jdbcTemplate.queryForObject("select count(*) from " + safeTable(table), Long.class);
            var wanted = value instanceof Number number ? number.longValue() : -1;
            var atLeast = table.equals("users") || table.equals(ContentBackupRestorer.AUDIT);
            var ok = actual != null && (atLeast ? actual >= wanted : actual == wanted);
            result.put(table, new Comparison(wanted, actual == null ? -1 : actual, ok));
        });
        return result;
    }

    private static String safeTable(String table) {
        if (!table.matches("[a-z_]+")) {
            throw new ContentBackupRestorer.InvalidBackupException("Tabla no válida en los conteos: " + table);
        }
        return table;
    }

    private static Timestamp timestamp(Object value) {
        if (value == null) {
            return Timestamp.from(Instant.now());
        }
        return Timestamp.from(OffsetDateTime.parse(value.toString()).toInstant());
    }

    /**
     * Result of an import.
     *
     * @param createdUsers accounts created
     * @param keptUsers accounts that already existed and were not changed
     * @param rows rows inserted per table
     * @param files files copied into the storage
     * @param counts count in Django against count here, per table
     */
    public record Report(List<String> createdUsers, List<String> keptUsers, Map<String, Integer> rows, int files,
                         Map<String, Comparison> counts) {
        public boolean countsMatch() {
            return counts.values().stream().allMatch(Comparison::ok);
        }
    }

    /**
     * Count of one table.
     */
    public record Comparison(long django, long api, boolean ok) {
    }
}
