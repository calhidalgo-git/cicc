package com.cicc.platform.overview.infrastructure;

import com.cicc.platform.overview.infrastructure.backup.ContentBackupRestorer;
import com.cicc.platform.overview.infrastructure.migration.DjangoBundleImporter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Phase 5: a ficticious bundle of {@code export_migration}, on its own H2 database, because the
 * import replaces the content.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${CICC_TEST_MIGRATION_DB_URL:jdbc:h2:mem:cicc-migration;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1}",
        "cicc.storage.dir=target/test-storage-migration"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DjangoBundleImportTest {
    private static final String DJANGO_HASH = "pbkdf2_sha256$1000$salfijo123$jMfx3ufxgikAaNJ3efK4G9aSV44rFzIfsFDqU5J+1rk=";
    private static final String STAMP = "2026-11-20T10:00:00+00:00";

    @Autowired
    private DjangoBundleImporter importer;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    @TempDir
    Path folder;

    private String bundle(String extraUser) {
        return """
                {"format": "cicc-migration", "version": 1,
                 "counts": {"users": 2, "learning_paths": 1, "lessons": 1, "progress_records": 1, "resources": 1,
                            "secrets": 1, "private_assets": 1, "audit_records": 1},
                 "users": [
                   {"username": "persona.django", "password": "%1$s", "full_name": "Persona Django", "active": true,
                    "roles": ["ROLE_EDITOR"], "created_at": "%2$s"}%3$s
                 ],
                 "tables": {
                   "resources": [{"id": 7, "title": "Abre la ruta", "area": "Mainframe", "kind": "Documento", "description": "x",
                                  "url": "", "published": true, "learning_path_id": 40, "created_at": "%2$s", "updated_at": "%2$s"}],
                   "resource_versions": [],
                   "learning_paths": [{"id": 40, "slug": "ruta-migrada", "title": "Ruta migrada", "area": "Mainframe",
                                       "description": "x", "intro_html": "", "position": 5, "official": false,
                                       "created_at": "%2$s", "updated_at": "%2$s"}],
                   "lessons": [{"id": 90, "learning_path_id": 40, "title": "Lección", "body_html": "<p>⟦secreto:3⟧</p>",
                                "body": "", "position": 1, "official_key": null, "created_at": "%2$s", "updated_at": "%2$s"}],
                   "section_pages": [], "section_blocks": [], "assessments": [], "questions": [],
                   "progress_records": [{"id": 1, "username": "persona.django", "lesson_id": 90,
                                         "created_at": "%2$s", "updated_at": "%2$s"}],
                   "attempts": [],
                   "audit_records": [{"id": 1, "username": "persona.django", "action": "Descarga recurso 7 versión 1",
                                      "created_at": "%2$s", "updated_at": "%2$s"}],
                   "secrets": [{"id": 3, "fingerprint": "%4$s", "ciphertext": "gAAAAA-ficticio", "context": "x",
                                "created_at": "%2$s", "updated_at": "%2$s"}],
                   "private_assets": [{"id": 5, "asset_key": "%5$s", "content_type": "image/png", "file_path": "assets/%5$s.bin",
                                       "size": 3, "created_at": "%2$s", "updated_at": "%2$s"}]
                 }}
                """.formatted(DJANGO_HASH, STAMP, extraUser, "f".repeat(64), "a".repeat(64));
    }

    @Test
    void importsAccountsContentAndFilesWithTheSameCounts() throws Exception {
        Files.deleteIfExists(Path.of("target/test-storage-migration/assets/" + "a".repeat(64) + ".bin"));
        Files.writeString(folder.resolve("bundle.json"), bundle(
                ", {\"username\": \"admin\", \"password\": \"x\", \"full_name\": \"\", \"active\": true, \"roles\": [\"ROLE_ADMIN\"]}"),
                StandardCharsets.UTF_8);
        Files.createDirectories(folder.resolve("files/assets"));
        Files.write(folder.resolve("files/assets/" + "a".repeat(64) + ".bin"), new byte[]{1, 2, 3});

        var report = importer.importBundle(folder);
        assertThat(report.createdUsers()).containsExactly("persona.django");
        assertThat(report.keptUsers()).containsExactly("admin");
        assertThat(report.files()).isEqualTo(1);
        assertThat(report.countsMatch()).as(report.counts().toString()).isTrue();
        assertThat(jdbcTemplate.queryForObject("select id from lessons where title = 'Lección'", Long.class)).isEqualTo(90L);
        assertThat(Files.exists(Path.of("target/test-storage-migration/assets/" + "a".repeat(64) + ".bin"))).isTrue();

        // The person signs in with the password of Django, and has the role of the bundle.
        mockMvc.perform(post("/api/v1/tokens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"persona.django\", \"password\": \"Migrada2026!\"}"))
                .andExpect(status().isOk());
        assertThat(jdbcTemplate.queryForObject(
                "select r.name from roles r join user_roles ur on ur.role_id = r.id join users u on u.id = ur.user_id "
                        + "where u.username = 'persona.django'", String.class)).isEqualTo("ROLE_EDITOR");

        // A second import finds progress and stops before touching anything.
        assertThatThrownBy(() -> importer.importBundle(folder)).isInstanceOf(ContentBackupRestorer.TargetNotEmptyException.class);
    }
}
