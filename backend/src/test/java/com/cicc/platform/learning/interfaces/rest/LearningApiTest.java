package com.cicc.platform.learning.interfaces.rest;

import com.cicc.platform.learning.application.commandservices.LearningPathCommandService;
import com.cicc.platform.learning.domain.model.commands.SeedOfficialCoursesCommand;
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
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The learning context over H2: official courses seeded at start-up, reading, progress and
 * editing with the permissions of each role.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LearningApiTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LearningPathCommandService learningPathCommandService;

    private String createPath(String editorToken, String body) throws Exception {
        var result = mockMvc.perform(post("/api/v1/learning-paths")
                        .header("Authorization", bearer(editorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return result.getResponse().getContentAsString();
    }

    @Test
    void theThreeOfficialCoursesAreSeededWithTheirLessons() throws Exception {
        var token = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        mockMvc.perform(get("/api/v1/learning-paths").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.slug == 'fundamentos-qa')].lessonCount").value(hasItem(6)))
                .andExpect(jsonPath("$[?(@.slug == 'qa-avanzado')].lessonCount").value(hasItem(11)))
                .andExpect(jsonPath("$[?(@.slug == 'certificacion-requerimiento')].official").value(hasItem(true)));
    }

    @Test
    void seedingAgainCreatesNothing() {
        var summary = learningPathCommandService.handle(new SeedOfficialCoursesCommand());
        assertThat(summary.paths()).isZero();
        assertThat(summary.lessons()).isZero();
    }

    @Test
    void coverAndLessonHaveIntroductionNavigationAndSafeHtml() throws Exception {
        var token = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        mockMvc.perform(get("/api/v1/learning-paths/fundamentos-qa").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.introHtml").isNotEmpty())
                .andExpect(jsonPath("$.lessons.length()").value(6))
                .andExpect(jsonPath("$.percent").value(0));
        mockMvc.perform(get("/api/v1/learning-paths/fundamentos-qa/lessons/1").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.total").value(6))
                .andExpect(jsonPath("$.previousPosition").value(nullValue()))
                .andExpect(jsonPath("$.nextPosition").value(2))
                .andExpect(jsonPath("$.bodyHtml").value(not(containsString("<script"))));
    }

    @Test
    void unknownPathOrLessonGives404() throws Exception {
        var token = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        mockMvc.perform(get("/api/v1/learning-paths/no-existe").header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/learning-paths/fundamentos-qa/lessons/99").header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void participantCompletesALessonAndTheProgressIsTheirOwn() throws Exception {
        var token = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var other = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var lesson = mockMvc.perform(get("/api/v1/learning-paths/fundamentos-qa/lessons/2").header("Authorization", bearer(token)))
                .andReturn().getResponse().getContentAsString();
        Integer lessonId = JsonPath.read(lesson, "$.id");
        mockMvc.perform(post("/api/v1/lessons/%d/completions".formatted(lessonId)).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true));
        // Twice changes nothing.
        mockMvc.perform(post("/api/v1/lessons/%d/completions".formatted(lessonId)).header("Authorization", bearer(token)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/learning-paths/fundamentos-qa").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$.completedCount").value(1))
                .andExpect(jsonPath("$.percent").value(17));
        mockMvc.perform(get("/api/v1/lessons").header("Authorization", bearer(token)))
                .andExpect(jsonPath("$[?(@.id == %d)].completed".formatted(lessonId)).value(hasItem(true)));
        mockMvc.perform(get("/api/v1/learning-paths/fundamentos-qa").header("Authorization", bearer(other)))
                .andExpect(jsonPath("$.completedCount").value(0));
    }

    @Test
    void completingAnUnknownLessonGives404() throws Exception {
        var token = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        mockMvc.perform(post("/api/v1/lessons/999999/completions").header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void participantCannotEditContent() throws Exception {
        var token = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        mockMvc.perform(post("/api/v1/learning-paths")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"X\", \"area\": \"Transversal\", \"description\": \"x\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void editorCreatesPathsWithoutTakingOfficialSlugs() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var created = createPath(editor, "{\"title\": \"Fundamentos QA\", \"area\": \"Transversal\", \"description\": \"Copia local\"}");
        assertThat((String) JsonPath.read(created, "$.slug")).startsWith("fundamentos-qa-");
        assertThat((Boolean) JsonPath.read(created, "$.official")).isFalse();
        mockMvc.perform(post("/api/v1/learning-paths")
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Otra\", \"slug\": \"qa-avanzado\", \"area\": \"Transversal\", \"description\": \"x\"}"))
                .andExpect(status().isUnprocessableContent());
        var slug = "ruta-propia-" + nextNumber();
        createPath(editor, "{\"title\": \"Propia\", \"slug\": \"%s\", \"area\": \"Transversal\", \"description\": \"x\"}".formatted(slug));
        mockMvc.perform(post("/api/v1/learning-paths")
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Repetida\", \"slug\": \"%s\", \"area\": \"Transversal\", \"description\": \"x\"}".formatted(slug)))
                .andExpect(status().isConflict());
    }

    @Test
    void officialCourseKeepsItsSlugButCanBeEdited() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var path = mockMvc.perform(get("/api/v1/learning-paths/certificacion-requerimiento").header("Authorization", bearer(editor)))
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(path, "$.id");
        mockMvc.perform(put("/api/v1/learning-paths/%d".formatted(id))
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Certificación\", \"slug\": \"otra-direccion\", \"area\": \"Transversal\", \"description\": \"x\", \"position\": 3}"))
                .andExpect(status().isUnprocessableContent());
        mockMvc.perform(put("/api/v1/learning-paths/%d".formatted(id))
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Certificación de un Requerimiento\", \"area\": \"Transversal\", \"description\": \"Descripción nueva\", \"position\": 3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("certificacion-requerimiento"))
                .andExpect(jsonPath("$.description").value("Descripción nueva"));
    }

    @Test
    void editorAddsAndEditsLessonsWithUniquePositionsAndSafeHtml() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        var path = createPath(editor, "{\"title\": \"Ruta con lecciones %d\", \"area\": \"Distribuido\", \"description\": \"x\"}".formatted(nextNumber()));
        Integer pathId = JsonPath.read(path, "$.id");
        String slug = JsonPath.read(path, "$.slug");
        var lesson = mockMvc.perform(post("/api/v1/learning-paths/%d/lessons".formatted(pathId))
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Uno\", \"bodyHtml\": \"<p>Texto</p><script>alert(1)</script>\", \"position\": 1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bodyHtml").value("<p>Texto</p>"))
                .andExpect(jsonPath("$.body").value("Texto"))
                .andExpect(jsonPath("$.official").value(false))
                .andReturn().getResponse().getContentAsString();
        mockMvc.perform(post("/api/v1/learning-paths/%d/lessons".formatted(pathId))
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Dos\", \"position\": 1}"))
                .andExpect(status().isConflict());
        Integer lessonId = JsonPath.read(lesson, "$.id");
        mockMvc.perform(put("/api/v1/lessons/%d".formatted(lessonId))
                        .header("Authorization", bearer(editor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Uno editada\", \"bodyHtml\": \"<h2>Nuevo</h2>\", \"position\": 5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.position").value(5));
        mockMvc.perform(get("/api/v1/learning-paths/%s/lessons/5".formatted(slug)).header("Authorization", bearer(editor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Uno editada"));
    }

    @Test
    void evaluatorCannotEditLessons() throws Exception {
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        mockMvc.perform(put("/api/v1/lessons/1")
                        .header("Authorization", bearer(evaluator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"X\", \"position\": 1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidTitleGives400() throws Exception {
        var editor = tokenFor(mockMvc, "ROLE_EDITOR");
        mockMvc.perform(post("/api/v1/learning-paths")
                        .header("Authorization", bearer(editor))
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"\", \"area\": \"Transversal\", \"description\": \"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value("el título no puede ser nulo o vacío"));
    }
}
