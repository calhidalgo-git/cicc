package com.cicc.platform.assessment.interfaces.rest;

import com.cicc.platform.assessment.application.commandservices.AttemptCommandService;
import com.cicc.platform.assessment.domain.model.commands.CloseExpiredAttemptsCommand;
import com.cicc.platform.assessment.domain.model.commands.SaveAnswersCommand;
import com.cicc.platform.iam.interfaces.acl.IamContextFacade;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import static com.cicc.platform.support.ApiTestSupport.PASSWORD;
import static com.cicc.platform.support.ApiTestSupport.adminToken;
import static com.cicc.platform.support.ApiTestSupport.bearer;
import static com.cicc.platform.support.ApiTestSupport.nextNumber;
import static com.cicc.platform.support.ApiTestSupport.signIn;
import static com.cicc.platform.support.ApiTestSupport.tokenFor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The assessment context over H2, following the tests asked by T07.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AssessmentApiTest {
    private static final String SECRET_EXPLANATION = "Explicación secreta %d";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AttemptCommandService attemptCommandService;

    @Autowired
    private IamContextFacade iamContextFacade;

    /**
     * An assessment with three questions whose correct options are 0, 1 and 2.
     */
    private record Exam(int id, int[] questions, String explanation) {
    }

    private Exam createExam(String evaluator, int maxAttempts) throws Exception {
        var number = nextNumber();
        var body = mockMvc.perform(post("/api/v1/assessments")
                        .header("Authorization", bearer(evaluator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Evaluación %d\", \"area\": \"Mainframe\", \"minutes\": 20, \"passScore\": 70, \"maxAttempts\": %d}"
                                .formatted(number, maxAttempts)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.id");
        var explanation = SECRET_EXPLANATION.formatted(number);
        var questions = new int[3];
        for (int i = 0; i < 3; i++) {
            var question = mockMvc.perform(post("/api/v1/assessments/%d/questions".formatted(id))
                            .header("Authorization", bearer(evaluator))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"text\": \"Pregunta %d\", \"options\": [\"a\", \"b\", \"c\"], \"correct\": %d, \"explanation\": \"%s\"}"
                                    .formatted(i, i, explanation)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            questions[i] = JsonPath.read(question, "$.id");
        }
        return new Exam(id, questions, explanation);
    }

    private int start(String token, Exam exam) throws Exception {
        var body = mockMvc.perform(post("/api/v1/assessments/%d/attempts".formatted(exam.id())).header("Authorization", bearer(token)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private void answer(String token, int attempt, String json, int expectedStatus) throws Exception {
        mockMvc.perform(put("/api/v1/attempts/%d/answers".formatted(attempt))
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void participantTakesAnAssessmentFromStartToResults() throws Exception {
        var exam = createExam(tokenFor(mockMvc, "ROLE_EVALUATOR"), 0);
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        mockMvc.perform(get("/api/v1/assessments/%d".formatted(exam.id())).header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.questionCount").value(3))
                .andExpect(jsonPath("$.canStart").value(true))
                .andExpect(jsonPath("$.attemptsLeft").isEmpty());
        var attempt = start(participant, exam);
        // A second start returns the same open attempt.
        mockMvc.perform(post("/api/v1/assessments/%d/attempts".formatted(exam.id())).header("Authorization", bearer(participant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(attempt));
        answer(participant, attempt, "{\"%d\": 0, \"%d\": 1, \"%d\": 0}".formatted(exam.questions()[0], exam.questions()[1], exam.questions()[2]), 200);
        mockMvc.perform(post("/api/v1/attempts/%d/submissions".formatted(attempt)).header("Authorization", bearer(participant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finished").value(true))
                .andExpect(jsonPath("$.score").value(66.7))
                .andExpect(jsonPath("$.passed").value(false))
                .andExpect(jsonPath("$.results.length()").value(3))
                .andExpect(jsonPath("$.results[2].correctOption").value("c"))
                .andExpect(jsonPath("$.results[2].right").value(false))
                .andExpect(jsonPath("$.results[0].explanation").value(exam.explanation()));
        // Submitting again changes nothing; saving after it gives 409 closed.
        mockMvc.perform(post("/api/v1/attempts/%d/submissions".formatted(attempt)).header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.score").value(66.7));
        mockMvc.perform(put("/api/v1/attempts/%d/answers".formatted(attempt)).header("Authorization", bearer(participant))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.details").value("closed"));
        mockMvc.perform(get("/api/v1/attempts").header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$[*].id").value(hasItem(attempt)));
        mockMvc.perform(get("/api/v1/audit-records").header("Authorization", bearer(adminToken(mockMvc))))
                .andExpect(jsonPath("$[*].action").value(hasItem("Inicio evaluación %d".formatted(exam.id()))))
                .andExpect(jsonPath("$[*].action").value(hasItem("Finaliza evaluación %d: 66.7%%".formatted(attempt))));
    }

    @Test
    void theOpenExamNeverShowsTheCorrectAnswersOrTheExplanations() throws Exception {
        var exam = createExam(tokenFor(mockMvc, "ROLE_EVALUATOR"), 0);
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var attempt = start(participant, exam);
        var body = mockMvc.perform(get("/api/v1/attempts/%d".formatted(attempt)).header("Authorization", bearer(participant)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(3))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain(exam.explanation()).doesNotContain("\"correct\"").doesNotContain("\"explanation\"");
    }

    @Test
    void editingTheBankDoesNotChangeOpenOrFinishedAttempts() throws Exception {
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        var exam = createExam(evaluator, 0);
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var attempt = start(participant, exam);
        answer(participant, attempt, "{\"%d\": 0}".formatted(exam.questions()[0]), 200);
        // The evaluator changes the statement and the correct option of the first question.
        mockMvc.perform(put("/api/v1/questions/%d".formatted(exam.questions()[0]))
                        .header("Authorization", bearer(evaluator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Texto cambiado\", \"options\": [\"a\", \"b\"], \"correct\": 1, \"explanation\": \"nueva\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/attempts/%d".formatted(attempt)).header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.questions[0].text").value("Pregunta 0"))
                .andExpect(jsonPath("$.questions[0].options.length()").value(3));
        mockMvc.perform(post("/api/v1/attempts/%d/submissions".formatted(attempt)).header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.results[0].right").value(true))
                .andExpect(jsonPath("$.score").value(33.3));
        // And after the attempt is closed, another change still does not alter it.
        mockMvc.perform(put("/api/v1/questions/%d".formatted(exam.questions()[1]))
                        .header("Authorization", bearer(evaluator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Otro\", \"options\": [\"x\", \"y\"], \"correct\": 0, \"explanation\": \"z\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/attempts/%d".formatted(attempt)).header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.score").value(33.3))
                .andExpect(jsonPath("$.results[1].text").value("Pregunta 1"));
    }

    @Test
    void invalidAnswersGive400() throws Exception {
        var exam = createExam(tokenFor(mockMvc, "ROLE_EVALUATOR"), 0);
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var attempt = start(participant, exam);
        answer(participant, attempt, "{\"999999\": 0}", 400);
        answer(participant, attempt, "{\"%d\": 3}".formatted(exam.questions()[0]), 400);
        answer(participant, attempt, "{\"%d\": true}".formatted(exam.questions()[0]), 400);
        answer(participant, attempt, "{\"%d\": 1.0}".formatted(exam.questions()[0]), 400);
        answer(participant, attempt, "[1, 2]", 400);
        answer(participant, attempt, "no es json", 400);
    }

    @Test
    void anotherPersonCannotReachTheAttempt() throws Exception {
        var exam = createExam(tokenFor(mockMvc, "ROLE_EVALUATOR"), 0);
        var owner = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var other = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var attempt = start(owner, exam);
        mockMvc.perform(get("/api/v1/attempts/%d".formatted(attempt)).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
        answer(other, attempt, "{}", 404);
        mockMvc.perform(post("/api/v1/attempts/%d/submissions".formatted(attempt)).header("Authorization", bearer(other)))
                .andExpect(status().isNotFound());
    }

    @Test
    void attemptLimitAllowsUpToTheLimitAndThenGives403() throws Exception {
        var exam = createExam(tokenFor(mockMvc, "ROLE_EVALUATOR"), 1);
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var attempt = start(participant, exam);
        mockMvc.perform(post("/api/v1/attempts/%d/submissions".formatted(attempt)).header("Authorization", bearer(participant)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/assessments/%d/attempts".formatted(exam.id())).header("Authorization", bearer(participant)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/assessments/%d".formatted(exam.id())).header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.attemptsUsed").value(1))
                .andExpect(jsonPath("$.attemptsLeft").value(0))
                .andExpect(jsonPath("$.canStart").value(false));
    }

    @Test
    void expiredAttemptsAreClosedAndSavingThemGivesExpired() throws Exception {
        var exam = createExam(tokenFor(mockMvc, "ROLE_EVALUATOR"), 0);
        var username = "vence." + nextNumber();
        mockMvc.perform(post("/api/v1/users").header("Authorization", bearer(adminToken(mockMvc)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, PASSWORD)))
                .andExpect(status().isCreated());
        var participant = signIn(mockMvc, username, PASSWORD);
        var first = start(participant, exam);
        var userId = iamContextFacade.fetchUserIdByUsername(username);
        var later = Instant.now().plus(Duration.ofHours(1));
        var save = attemptCommandService.handle(new SaveAnswersCommand(userId, (long) first, Map.of(), later));
        assertThat(save.isFailure()).isTrue();
        mockMvc.perform(get("/api/v1/attempts/%d".formatted(first)).header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.finished").value(true));
        var second = start(participant, exam);
        assertThat(attemptCommandService.handle(new CloseExpiredAttemptsCommand(later))).isGreaterThanOrEqualTo(1);
        // Closing again finds nothing more of this person.
        attemptCommandService.handle(new CloseExpiredAttemptsCommand(later));
        mockMvc.perform(get("/api/v1/attempts/%d".formatted(second)).header("Authorization", bearer(participant)))
                .andExpect(jsonPath("$.finished").value(true))
                .andExpect(jsonPath("$.score").value(0.0));
    }

    @Test
    void anAssessmentWithoutQuestionsCannotStart() throws Exception {
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        var body = mockMvc.perform(post("/api/v1/assessments").header("Authorization", bearer(evaluator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Vacía\", \"area\": \"Distribuido\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.minutes").value(20))
                .andExpect(jsonPath("$.passScore").value(70))
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(body, "$.id");
        mockMvc.perform(post("/api/v1/assessments/%d/attempts".formatted(id)).header("Authorization", bearer(tokenFor(mockMvc, "ROLE_PARTICIPANT"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyEvaluatorsManageTheBankAndQuestionsAreValidated() throws Exception {
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        var participant = tokenFor(mockMvc, "ROLE_PARTICIPANT");
        var exam = createExam(evaluator, 0);
        mockMvc.perform(get("/api/v1/questions").header("Authorization", bearer(participant))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/questions").header("Authorization", bearer(evaluator))).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/assessments").header("Authorization", bearer(participant))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\": \"X\", \"area\": \"Y\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/assessments/%d/questions".formatted(exam.id())).header("Authorization", bearer(evaluator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Una sola\", \"options\": [\"a\"], \"correct\": 0, \"explanation\": \"x\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/assessments/%d/questions".formatted(exam.id())).header("Authorization", bearer(evaluator))
                        .header("Accept-Language", "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"Fuera\", \"options\": [\"a\", \"b\"], \"correct\": 2, \"explanation\": \"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value("el índice debe corresponder a una opción, comenzando en cero"));
        mockMvc.perform(post("/api/v1/assessments").header("Authorization", bearer(evaluator))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\": \"X\", \"area\": \"Y\", \"minutes\": 500}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aPathIdThatIsNotANumberGives400() throws Exception {
        mockMvc.perform(get("/api/v1/attempts/abc").header("Authorization", bearer(tokenFor(mockMvc, "ROLE_PARTICIPANT"))))
                .andExpect(status().isBadRequest());
    }
}
