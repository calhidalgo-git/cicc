package com.cicc.platform.learning.interfaces.rest;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static com.cicc.platform.support.ApiTestSupport.bearer;
import static com.cicc.platform.support.ApiTestSupport.nextNumber;
import static com.cicc.platform.support.ApiTestSupport.tokenFor;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Moving a lesson to another path: the progress goes with it, official lessons stay put.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MoveLessonApiTest {
    @Autowired
    private MockMvc mockMvc;

    private String create(String token, String url, String body) throws Exception {
        return mockMvc.perform(post(url)
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    private ResultActions move(String token, Object lessonId, String body) throws Exception {
        return mockMvc.perform(put("/api/v1/lessons/%s/learning-path".formatted(lessonId))
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    void lessonMovesWithItsProgressWhenThePositionIsFree() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var number = nextNumber();
        var from = create(editor, "/api/v1/learning-paths", "{\"title\": \"Origen %d\", \"area\": \"Mainframe\", \"description\": \"x\"}".formatted(number));
        var to = create(editor, "/api/v1/learning-paths", "{\"title\": \"Destino %d\", \"area\": \"Distribuido\", \"description\": \"x\"}".formatted(number));
        Integer fromId = JsonPath.read(from, "$.id");
        Integer toId = JsonPath.read(to, "$.id");
        String toSlug = JsonPath.read(to, "$.slug");
        var lesson = create(editor, "/api/v1/learning-paths/%d/lessons".formatted(fromId), "{\"title\": \"Se muda\", \"position\": 1}");
        create(editor, "/api/v1/learning-paths/%d/lessons".formatted(toId), "{\"title\": \"Ya estaba\", \"position\": 1}");
        Integer lessonId = JsonPath.read(lesson, "$.id");
        mockMvc.perform(post("/api/v1/lessons/%d/completions".formatted(lessonId))
                        .header("Authorization", bearer(participant)))
                .andExpect(status().isOk());

        move(editor, lessonId, "{\"learningPathId\": %d, \"position\": 1}".formatted(toId)).andExpect(status().isConflict());
        move(editor, lessonId, "{\"learningPathId\": 999999, \"position\": 2}").andExpect(status().isNotFound());
        move(participant, lessonId, "{\"learningPathId\": %d, \"position\": 2}".formatted(toId)).andExpect(status().isForbidden());
        move(editor, lessonId, "{\"learningPathId\": %d, \"position\": 2}".formatted(toId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.position").value(2));

        mockMvc.perform(get("/api/v1/learning-paths/%s/lessons/2".formatted(toSlug)).header("Authorization", bearer(participant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Se muda"))
                .andExpect(jsonPath("$.completed").value(true));
    }

    @Test
    void officialLessonsStayInTheirCourse() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var official = mockMvc.perform(get("/api/v1/learning-paths/fundamentos-qa/lessons/1").header("Authorization", bearer(editor)))
                .andReturn().getResponse().getContentAsString();
        Integer lessonId = JsonPath.read(official, "$.id");
        var target = create(editor, "/api/v1/learning-paths",
                "{\"title\": \"Destino oficial %d\", \"area\": \"Mainframe\", \"description\": \"x\"}".formatted(nextNumber()));
        Integer targetId = JsonPath.read(target, "$.id");
        move(editor, lessonId, "{\"learningPathId\": %d, \"position\": 1}".formatted(targetId))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));
    }
}
