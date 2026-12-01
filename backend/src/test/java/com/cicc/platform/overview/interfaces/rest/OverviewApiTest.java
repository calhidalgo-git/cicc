package com.cicc.platform.overview.interfaces.rest;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static com.cicc.platform.support.ApiTestSupport.bearer;
import static com.cicc.platform.support.ApiTestSupport.nextNumber;
import static com.cicc.platform.support.ApiTestSupport.tokenFor;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Global search and dashboard over H2.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OverviewApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void searchFindsEveryKindOfContentAndHidesTheoryOfClosedSections() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var word = "zafiro" + nextNumber();
        mockMvc.perform(post("/api/v1/resources").header("Authorization", bearer(editor)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Guía %s\", \"area\": \"Mainframe\", \"description\": \"x\"}".formatted(word)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/resources").header("Authorization", bearer(editor)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Oculta %s\", \"area\": \"Mainframe\", \"description\": \"x\", \"published\": false}".formatted(word)))
                .andExpect(status().isCreated());
        var path = mockMvc.perform(post("/api/v1/learning-paths").header("Authorization", bearer(editor)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Ruta %s\", \"area\": \"Transversal\", \"description\": \"x\"}".formatted(word)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Integer pathId = JsonPath.read(path, "$.id");
        mockMvc.perform(post("/api/v1/learning-paths/%d/lessons".formatted(pathId)).header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Lección\", \"bodyHtml\": \"<p>Texto con %s</p>\", \"position\": 1}".formatted(word)))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/v1/section-pages/audit").header("Authorization", bearer(editor)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Auditoría\", \"introHtml\": \"<p>%s</p>\"}".formatted(word)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/assessments").header("Authorization", bearer(evaluator)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Evaluación %s\", \"area\": \"Mainframe\"}".formatted(word)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/search").param("q", word.toUpperCase()).header("Authorization", bearer(evaluator)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resources.length()").value(1))
                .andExpect(jsonPath("$.lessons.length()").value(1))
                .andExpect(jsonPath("$.paths.length()").value(1))
                .andExpect(jsonPath("$.assessments.length()").value(1))
                .andExpect(jsonPath("$.theory[*].slug").value(hasItem("audit")));
        // A participant cannot open the audit section, so its theory is not found.
        mockMvc.perform(get("/api/v1/search").param("q", word).header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.theory[*].slug").value(not(hasItem("audit"))));
        mockMvc.perform(get("/api/v1/search").header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.resources.length()").value(0))
                .andExpect(jsonPath("$.lessons.length()").value(0));
    }

    @Test
    void dashboardRecommendsTheFirstAssessmentNotPassed() throws Exception {
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var body = mockMvc.perform(get("/api/v1/dashboard").header("Authorization", bearer(participant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths[*].slug").value(hasItem("fundamentos-qa")))
                .andExpect(jsonPath("$.lessonCount").value(greaterThanOrEqualTo(23)))
                .andExpect(jsonPath("$.progressCount").value(0))
                .andReturn().getResponse().getContentAsString();
        // Create an assessment with one question and pass it: the recommendation moves on.
        var created = mockMvc.perform(post("/api/v1/assessments").header("Authorization", bearer(evaluator)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Primera %d\", \"area\": \"Mainframe\", \"passScore\": 50}".formatted(nextNumber())))
                .andReturn().getResponse().getContentAsString();
        Integer assessmentId = JsonPath.read(created, "$.id");
        var question = mockMvc.perform(post("/api/v1/assessments/%d/questions".formatted(assessmentId)).header("Authorization", bearer(evaluator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"¿Sí?\", \"options\": [\"sí\", \"no\"], \"correct\": 0, \"explanation\": \"x\"}"))
                .andReturn().getResponse().getContentAsString();
        Integer questionId = JsonPath.read(question, "$.id");
        var attempt = mockMvc.perform(post("/api/v1/assessments/%d/attempts".formatted(assessmentId)).header("Authorization", bearer(participant)))
                .andReturn().getResponse().getContentAsString();
        Integer attemptId = JsonPath.read(attempt, "$.id");
        mockMvc.perform(put("/api/v1/attempts/%d/answers".formatted(attemptId)).header("Authorization", bearer(participant))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"%d\": 0}".formatted(questionId)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/attempts/%d/submissions".formatted(attemptId)).header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.passed").value(true));
        mockMvc.perform(get("/api/v1/dashboard").header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.recommended.id").value(not(assessmentId)));
        org.assertj.core.api.Assertions.assertThat(body).contains("\"areaNames\"");
    }
}
