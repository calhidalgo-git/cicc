package com.cicc.platform.overview.interfaces.rest;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;

import static com.cicc.platform.support.ApiTestSupport.adminToken;
import static com.cicc.platform.support.ApiTestSupport.bearer;
import static com.cicc.platform.support.ApiTestSupport.tokenFor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Restore of the content backup. It runs on its own H2 database, because a restore replaces the
 * content that the other tests use. One test walks the whole cycle, in order.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${CICC_TEST_RESTORE_DB_URL:jdbc:h2:mem:cicc-restore;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1}",
        "cicc.storage.dir=target/test-storage-restore"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BackupRestoreApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private ResultActions restore(String token, byte[] content) throws Exception {
        return mockMvc.perform(multipart("/api/v1/backups/restorations")
                .file(new MockMultipartFile("file", "cicc-content-backup.json", MediaType.APPLICATION_JSON_VALUE, content))
                .header("Authorization", bearer(token))
                .header("Accept-Language", "es"));
    }

    private int count(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, Integer.class, args);
    }

    @Test
    @Order(2)
    void backupRoundTripRestoresContentAndProgressOnlyOnANewInstallation() throws Exception {
        var admin = adminToken(mockMvc);
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");

        // Some content and progress of a person.
        var lesson = mockMvc.perform(get("/api/v1/learning-paths/fundamentos-qa/lessons/1").header("Authorization", bearer(participant)))
                .andReturn().getResponse().getContentAsString();
        Integer lessonId = JsonPath.read(lesson, "$.id");
        mockMvc.perform(post("/api/v1/lessons/%d/completions".formatted(lessonId)).header("Authorization", bearer(participant)))
                .andExpect(status().isOk());
        var exam = mockMvc.perform(post("/api/v1/assessments")
                        .header("Authorization", bearer(evaluator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Evaluación de respaldo\", \"area\": \"Mainframe\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer examId = JsonPath.read(exam, "$.id");
        mockMvc.perform(post("/api/v1/assessments/%d/questions".formatted(examId))
                        .header("Authorization", bearer(evaluator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"¿Pregunta?\", \"options\": [\"sí\", \"no\"], \"correct\": 0, \"explanation\": \"Porque sí.\"}"))
                .andExpect(status().isCreated());
        var attempt = mockMvc.perform(post("/api/v1/assessments/%d/attempts".formatted(examId)).header("Authorization", bearer(participant)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer attemptId = JsonPath.read(attempt, "$.id");
        mockMvc.perform(post("/api/v1/attempts/%d/submissions".formatted(attemptId)).header("Authorization", bearer(participant)))
                .andExpect(status().isOk());

        // A resource that opens a path: in the file resources come before the paths.
        var pathId = jdbcTemplate.queryForObject("select id from learning_paths where slug = 'fundamentos-qa'", Long.class);
        mockMvc.perform(post("/api/v1/resources")
                        .header("Authorization", bearer(tokenFor(mockMvc, "ROLE_EDITOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Abre el curso\", \"area\": \"Transversal\", \"description\": \"x\", \"learningPathId\": %d}"
                                .formatted(pathId)))
                .andExpect(status().isCreated());

        var backup = mockMvc.perform(post("/api/v1/backups").header("Authorization", bearer(admin)))
                .andReturn().getResponse().getContentAsByteArray();
        var lessonsInBackup = count("select count(*) from lessons");

        // Not on a database that already has progress.
        restore(admin, backup)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.details").value("La base ya tiene avance o intentos: el respaldo solo se restaura en una instalación nueva."));

        // A new installation: the same accounts, no progress, and the content changed meanwhile.
        jdbcTemplate.update("delete from attempts");
        jdbcTemplate.update("delete from progress_records");
        jdbcTemplate.update("update lessons set title = 'Cambiado después del respaldo' where id = ?", lessonId);
        jdbcTemplate.update("delete from questions");
        jdbcTemplate.update("delete from assessments");
        var auditBefore = count("select count(*) from audit_records");

        restore(tokenFor(mockMvc, "ROLE_EVALUATOR"), backup).andExpect(status().isForbidden());
        var restored = restore(admin, backup)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat((Integer) JsonPath.read(restored, "$.restored.progress_records")).isEqualTo(1);
        assertThat((Integer) JsonPath.read(restored, "$.restored.attempts")).isEqualTo(1);

        assertThat(count("select count(*) from lessons")).isEqualTo(lessonsInBackup);
        assertThat(jdbcTemplate.queryForObject("select title from lessons where id = ?", String.class, lessonId))
                .isNotEqualTo("Cambiado después del respaldo");
        assertThat(count("select count(*) from questions where assessment_id = ?", examId)).isEqualTo(1);
        assertThat(count("select count(*) from resources where learning_path_id = ?", pathId)).isEqualTo(1);
        // The audit of the backup is added to the one there was, plus the restore itself.
        assertThat(count("select count(*) from audit_records")).isGreaterThan(auditBefore);
        assertThat(count("select count(*) from audit_records where action like 'Restauración respaldo de contenido: %'")).isEqualTo(1);

        // The person sees their progress and their result again.
        mockMvc.perform(get("/api/v1/learning-paths/fundamentos-qa/lessons/1").header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.completed").value(true));
        mockMvc.perform(get("/api/v1/attempts").header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$[0].id").value(attemptId));

        // New rows get ids after the restored ones.
        mockMvc.perform(post("/api/v1/assessments")
                        .header("Authorization", bearer(evaluator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Después de restaurar\", \"area\": \"Distribuido\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(examId + 1));
        mockMvc.perform(put("/api/v1/lessons/%d".formatted(lessonId))
                        .header("Authorization", bearer(tokenFor(mockMvc, "ROLE_EDITOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Editada tras restaurar\", \"bodyHtml\": \"<p>ok</p>\", \"position\": 1}"))
                .andExpect(status().isOk());
    }

    @Test
    @Order(1)
    void invalidFilesAndUnknownPeopleRestoreNothing() throws Exception {
        var admin = adminToken(mockMvc);
        restore(admin, "no es json".getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value("El archivo no es un JSON válido."));
        restore(admin, "{\"format\": \"otro\", \"version\": 1, \"tables\": {}}".getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isBadRequest());

        var backup = new String(mockMvc.perform(post("/api/v1/backups").header("Authorization", bearer(admin)))
                .andReturn().getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        var lessons = count("select count(*) from lessons");
        var withStranger = backup.replace("\"progress_records\":[]",
                "\"progress_records\":[{\"id\":900,\"username\":\"persona.inexistente\",\"lesson_id\":1,"
                        + "\"created_at\":\"2026-01-01T00:00:00Z\",\"updated_at\":\"2026-01-01T00:00:00Z\"}]");
        assertThat(withStranger).isNotEqualTo(backup);
        restore(admin, withStranger.getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value("Faltan estas cuentas, créalas antes de restaurar: persona.inexistente"));
        assertThat(count("select count(*) from lessons")).isEqualTo(lessons);
    }
}
