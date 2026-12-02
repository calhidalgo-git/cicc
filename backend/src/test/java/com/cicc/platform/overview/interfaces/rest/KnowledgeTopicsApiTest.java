package com.cicc.platform.overview.interfaces.rest;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;

import static com.cicc.platform.support.ApiTestSupport.bearer;
import static com.cicc.platform.support.ApiTestSupport.nextNumber;
import static com.cicc.platform.support.ApiTestSupport.tokenFor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The knowledge of the area inside the library: each topic groups its courses, with progress.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class KnowledgeTopicsApiTest {
    @Autowired
    private MockMvc mockMvc;

    private ResultActions assign(String token, Object pathId, String topic) throws Exception {
        return mockMvc.perform(put("/api/v1/learning-paths/%s/topic".formatted(pathId))
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(topic == null ? "{\"topic\": null}" : "{\"topic\": \"%s\"}".formatted(topic)));
    }

    @Test
    void aPathPlacedInATopicShowsUpThereWithTheProgressOfThePerson() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var path = mockMvc.perform(post("/api/v1/learning-paths")
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Curso de incidentes %d\", \"area\": \"Mainframe\", \"description\": \"x\"}".formatted(nextNumber())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer pathId = JsonPath.read(path, "$.id");
        String slug = JsonPath.read(path, "$.slug");
        var lesson = mockMvc.perform(post("/api/v1/learning-paths/%d/lessons".formatted(pathId))
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Una\", \"position\": 1}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        mockMvc.perform(post("/api/v1/learning-paths/%d/lessons".formatted(pathId))
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Dos\", \"position\": 2}"))
                .andExpect(status().isCreated());

        assign(participant, pathId, "incidents").andExpect(status().isForbidden());
        assign(editor, pathId, "videos").andExpect(status().isBadRequest());
        assign(editor, pathId, "Mal Escrito").andExpect(status().isBadRequest());
        assign(editor, 999999, "incidents").andExpect(status().isNotFound());
        assign(editor, pathId, "incidents")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topic").value("incidents"));

        Integer lessonId = JsonPath.read(lesson, "$.id");
        mockMvc.perform(post("/api/v1/lessons/%d/completions".formatted(lessonId)).header("Authorization", bearer(participant)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/learning-paths").param("topic", "incidents").header("Authorization", bearer(participant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].slug").value(hasItem(slug)))
                .andExpect(jsonPath("$[*].slug").value(not(hasItem("fundamentos-qa"))));

        var body = mockMvc.perform(get("/api/v1/knowledge-topics").header("Authorization", bearer(participant)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<String> slugs = JsonPath.read(body, "$[*].slug");
        assertThat(slugs).containsExactly("knowledge", "environment", "mainframe", "distributed", "lifecycle", "tools",
                "procedures", "incidents", "glossary", "components");
        List<Map<String, Object>> courses = JsonPath.read(body, "$[?(@.slug == 'incidents')].courses[?(@.slug == '%s')]".formatted(slug));
        assertThat(courses).hasSize(1);
        assertThat(courses.getFirst()).containsEntry("lessonCount", 2).containsEntry("completedCount", 1).containsEntry("percent", 50);

        assign(editor, pathId, null).andExpect(status().isOk()).andExpect(jsonPath("$.topic").isEmpty());
        mockMvc.perform(get("/api/v1/learning-paths").param("topic", "incidents").header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$[*].slug").value(not(hasItem(slug))));
    }

    @Test
    void theOfficialCoursesComeWithTheirTopic() throws Exception {
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var body = mockMvc.perform(get("/api/v1/knowledge-topics").header("Authorization", bearer(participant)))
                .andReturn().getResponse().getContentAsString();
        List<String> lifecycle = JsonPath.read(body, "$[?(@.slug == 'lifecycle')].courses[*].slug");
        List<String> procedures = JsonPath.read(body, "$[?(@.slug == 'procedures')].courses[*].slug");
        assertThat(lifecycle).contains("fundamentos-qa", "qa-avanzado");
        assertThat(procedures).contains("certificacion-requerimiento");
    }
}
