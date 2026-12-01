package com.cicc.platform.assessment.domain;

import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.assessment.domain.model.aggregates.Attempt;
import com.cicc.platform.assessment.domain.model.aggregates.Question;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Grading, deadline and answers of an attempt, always from its copy of the questions (D8).
 */
class AttemptTest {
    private static final Instant NOW = Instant.parse("2026-11-30T15:00:00Z");

    private static Attempt started() {
        var assessment = Assessment.reconstitute(1L, "Fundamentos", "Mainframe", 20, 70, 0);
        var questions = List.of(
                Question.reconstitute(10L, 1L, "Uno", List.of("a", "b"), 0, "x"),
                Question.reconstitute(11L, 1L, "Dos", List.of("a", "b", "c"), 2, "y"),
                Question.reconstitute(12L, 1L, "Tres", List.of("a", "b"), 1, "z"));
        return Attempt.start(7L, assessment, questions, NOW);
    }

    @Test
    void deadlineIsTheStartPlusTheMinutes() {
        var attempt = started();
        assertThat(attempt.getDeadline()).isEqualTo(NOW.plus(Duration.ofMinutes(20)));
        assertThat(attempt.isExpired(NOW.plus(Duration.ofMinutes(19)))).isFalse();
        assertThat(attempt.isExpired(NOW.plus(Duration.ofMinutes(20)))).isTrue();
    }

    @Test
    void gradesWithOneDecimalLikeDjango() {
        var attempt = started().saveAnswers(Map.of("10", 0, "11", 2, "12", 0));
        attempt.finish();
        assertThat(attempt.isFinished()).isTrue();
        assertThat(attempt.getScore()).isEqualTo(66.7);
        // Finishing twice changes nothing.
        assertThat(attempt.finish().getScore()).isEqualTo(66.7);
    }

    @Test
    void unansweredQuestionsCountAsWrong() {
        assertThat(started().finish().getScore()).isEqualTo(0.0);
    }

    @Test
    void answersMustPointToQuestionsAndOptionsOfTheCopy() {
        var attempt = started();
        assertThat(attempt.acceptsAnswers(Map.of("10", 1))).isTrue();
        assertThat(attempt.acceptsAnswers(Map.of("99", 0))).isFalse();
        assertThat(attempt.acceptsAnswers(Map.of("10", 2))).isFalse();
        assertThat(attempt.acceptsAnswers(Map.of("11", -1))).isFalse();
    }

    @Test
    void closedAttemptRejectsAnswers() {
        var attempt = started().finish();
        assertThatThrownBy(() -> attempt.saveAnswers(Map.of("10", 0))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void anAssessmentWithoutQuestionsCannotStart() {
        var assessment = Assessment.reconstitute(1L, "Vacía", "Mainframe", 20, 70, 0);
        assertThatThrownBy(() -> Attempt.start(7L, assessment, List.of(), NOW)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void attemptLimitCountsFinishedAttempts() {
        var limited = Assessment.reconstitute(1L, "Con límite", "Mainframe", 20, 70, 2);
        assertThat(limited.allowsAnotherAttempt(1)).isTrue();
        assertThat(limited.allowsAnotherAttempt(2)).isFalse();
        var unlimited = Assessment.reconstitute(2L, "Sin límite", "Mainframe", 20, 70, 0);
        assertThat(unlimited.allowsAnotherAttempt(100)).isTrue();
    }
}
