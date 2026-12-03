package com.cicc.platform.overview.interfaces.rest;

import com.cicc.platform.vault.application.VaultService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static com.cicc.platform.support.ApiTestSupport.ADMIN_PASSWORD;
import static com.cicc.platform.support.ApiTestSupport.adminToken;
import static com.cicc.platform.support.ApiTestSupport.bearer;
import static com.cicc.platform.support.ApiTestSupport.tokenFor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BackupApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private VaultService vaultService;

    @Test
    void onlyTheAdministratorExportsAndTheExportIsAudited() throws Exception {
        mockMvc.perform(post("/api/v1/backups").header("Authorization", bearer(tokenFor(mockMvc, "ROLE_EVALUATOR"))))
                .andExpect(status().isForbidden());
        var admin = adminToken(mockMvc);
        mockMvc.perform(post("/api/v1/backups").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("cicc-content-backup.json")));
        mockMvc.perform(get("/api/v1/audit-records").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$[*].action").value(hasItem("Exportación respaldo de contenido")));
    }

    @Test
    void theBackupHasEveryTableInOrderAndPeopleByUsernameWithoutSecrets() throws Exception {
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var lesson = mockMvc.perform(get("/api/v1/learning-paths/fundamentos-qa/lessons/1").header("Authorization", bearer(participant)))
                .andReturn().getResponse().getContentAsString();
        Integer lessonId = JsonPath.read(lesson, "$.id");
        mockMvc.perform(post("/api/v1/lessons/%d/completions".formatted(lessonId)).header("Authorization", bearer(participant)))
                .andExpect(status().isOk());
        vaultService.protect("Valor-Que-No-Debe-Salir", "x");

        var body = mockMvc.perform(post("/api/v1/backups").header("Authorization", bearer(adminToken(mockMvc))))
                .andReturn().getResponse().getContentAsString();
        Map<String, Object> tables = JsonPath.read(body, "$.tables");
        assertThat(tables.keySet()).containsExactly("resources", "resource_versions", "learning_paths", "lessons", "section_pages",
                "section_blocks", "assessments", "questions", "progress_records", "attempts", "audit_records");
        List<Map<String, Object>> progress = JsonPath.read(body, "$.tables.progress_records");
        assertThat(progress).isNotEmpty();
        assertThat(progress.getFirst()).containsKey("username").doesNotContainKey("user_id");
        // The tables users, secrets and private_assets are not in the list above; nothing of them leaks.
        assertThat(body).doesNotContain(ADMIN_PASSWORD).doesNotContain("$2a$").doesNotContain("Valor-Que-No-Debe-Salir");
    }
}
