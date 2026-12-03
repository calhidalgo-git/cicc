package com.cicc.platform.content.interfaces.rest;

import com.cicc.platform.content.domain.model.valueobjects.Sections;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static com.cicc.platform.support.ApiTestSupport.adminToken;
import static com.cicc.platform.support.ApiTestSupport.bearer;
import static com.cicc.platform.support.ApiTestSupport.tokenFor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The menu and the theory of each section over H2.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContentApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void theMenuHasThe26SectionsOfDjangoWithTheKnowledgeInsideTheLibrary() {
        assertThat(Sections.all()).hasSize(26);
        assertThat(Sections.all().get(0).slug()).isEqualTo("dashboard");
        assertThat(Sections.all().get(1).slug()).isEqualTo("search");
        assertThat(Sections.all().get(2).slug()).isEqualTo("library");
        assertThat(Sections.all().get(3).slug()).isEqualTo("knowledge");
        assertThat(Sections.all().get(12).slug()).isEqualTo("components");
        assertThat(Sections.all().get(25).slug()).isEqualTo("backups");
        assertThat(Sections.all().stream().filter(section -> "library".equals(section.parent())))
                .extracting(section -> section.slug())
                .containsExactly("knowledge", "environment", "mainframe", "distributed", "lifecycle", "tools",
                        "procedures", "incidents", "glossary", "components");
        assertThat(Sections.all()).allSatisfy(section ->
                assertThat(section.group()).isIn("start", "learn", "evaluate", "manage"));
    }

    @Test
    void participantDoesNotSeeTheGatedSections() throws Exception {
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        mockMvc.perform(get("/api/v1/navigation").header("Authorization", bearer(participant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(19))
                .andExpect(jsonPath("$[0].slug").value("dashboard"))
                .andExpect(jsonPath("$[*].slug").value(hasItems("library", "paths", "assessments", "results")))
                .andExpect(jsonPath("$[*].slug").value(not(hasItem("questions"))))
                .andExpect(jsonPath("$[*].slug").value(not(hasItem("audit"))));
    }

    @Test
    void evaluatorSeesQuestionsReportsAndAuditButNotUsersOrBackups() throws Exception {
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        mockMvc.perform(get("/api/v1/navigation").header("Authorization", bearer(evaluator)))
                .andExpect(jsonPath("$[*].slug").value(hasItems("questions", "reports", "audit")))
                .andExpect(jsonPath("$[*].slug").value(not(hasItem("users"))))
                .andExpect(jsonPath("$[*].slug").value(not(hasItem("backups"))));
    }

    @Test
    void administratorSeesEverySection() throws Exception {
        mockMvc.perform(get("/api/v1/navigation").header("Authorization", bearer(adminToken(mockMvc))))
                .andExpect(jsonPath("$.length()").value(26));
    }

    @Test
    void everySectionHasAnEmptyPageAtStartAndGatedOnesGive403() throws Exception {
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        mockMvc.perform(get("/api/v1/section-pages/glossary").header("Authorization", bearer(participant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Glosario"));
        mockMvc.perform(get("/api/v1/section-pages/backups").header("Authorization", bearer(participant)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/section-pages/backups").header("Authorization", bearer(adminToken(mockMvc))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.empty").value(true));
        mockMvc.perform(get("/api/v1/section-pages/no-existe").header("Authorization", bearer(participant)))
                .andExpect(status().isNotFound());
    }

    @Test
    void editorWritesSafeTheoryThatEveryoneReads() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        mockMvc.perform(put("/api/v1/section-pages/tools")
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Herramientas\", \"introHtml\": \"<p>Intro</p><script>x()</script>\", \"blocks\": ["
                                + "{\"title\": \"ClearQuest\", \"bodyHtml\": \"<p>Seguimiento</p>\"},"
                                + "{\"title\": \"Excel\", \"bodyHtml\": \"<p onclick='x'>Tablas</p>\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.introHtml").value("<p>Intro</p>"))
                .andExpect(jsonPath("$.origin").value("ADMIN"));
        mockMvc.perform(get("/api/v1/section-pages/tools").header("Authorization", bearer(participant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.empty").value(false))
                .andExpect(jsonPath("$.blocks.length()").value(2))
                .andExpect(jsonPath("$.blocks[1].bodyHtml").value("<p>Tablas</p>"));
        // Writing again replaces the blocks.
        mockMvc.perform(put("/api/v1/section-pages/tools")
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Herramientas\", \"blocks\": [{\"title\": \"Solo uno\"}]}"))
                .andExpect(jsonPath("$.blocks.length()").value(1));
    }

    @Test
    void participantCannotWriteTheoryAndBlocksNeedATitle() throws Exception {
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        mockMvc.perform(put("/api/v1/section-pages/library")
                        .header("Authorization", bearer(participant))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"X\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/section-pages/library")
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Biblioteca\", \"blocks\": [{\"title\": \"\"}]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/v1/section-pages/no-existe")
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"X\"}"))
                .andExpect(status().isNotFound());
    }
}
