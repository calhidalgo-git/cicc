package com.cicc.platform.assessment.interfaces.rest.transform;

import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.assessment.domain.model.aggregates.Attempt;
import com.cicc.platform.assessment.interfaces.rest.resources.AttemptResource;
import com.cicc.platform.assessment.interfaces.rest.resources.AttemptResultRowResource;
import com.cicc.platform.assessment.interfaces.rest.resources.AttemptSummaryResource;
import com.cicc.platform.assessment.interfaces.rest.resources.ExamQuestionResource;

import java.util.List;

public class AttemptResourceFromEntityAssembler {
    /**
     * An open attempt never carries the correct answers or the explanations.
     */
    public static AttemptResource toResourceFromEntity(Attempt attempt, Assessment assessment) {
        if (!attempt.isFinished()) {
            var questions = attempt.getSnapshot().stream()
                    .map(question -> new ExamQuestionResource(question.id(), question.text(), question.options()))
                    .toList();
            return new AttemptResource(attempt.getId(), attempt.getAssessmentId(), assessment.getTitle(), attempt.getStartedAt(),
                    attempt.getDeadline(), false, null, null, questions, attempt.getAnswers(), List.of());
        }
        var results = attempt.getSnapshot().stream()
                .map(question -> {
                    var chosen = attempt.getAnswers().get(question.id().toString());
                    return new AttemptResultRowResource(question.id(), question.text(), question.options(), chosen,
                            question.correct(), question.options().get(question.correct()), question.explanation(),
                            chosen != null && chosen == question.correct());
                })
                .toList();
        return new AttemptResource(attempt.getId(), attempt.getAssessmentId(), assessment.getTitle(), attempt.getStartedAt(),
                attempt.getDeadline(), true, attempt.getScore(), assessment.isPassedWith(attempt.getScore()), List.of(),
                attempt.getAnswers(), results);
    }

    public static AttemptSummaryResource toSummaryFromEntity(Attempt attempt, Assessment assessment) {
        return new AttemptSummaryResource(attempt.getId(), attempt.getAssessmentId(), assessment.getTitle(), assessment.getArea(),
                attempt.getScore(), assessment.isPassedWith(attempt.getScore()), attempt.getStartedAt());
    }
}
