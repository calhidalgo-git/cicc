package com.cicc.platform.assessment.infrastructure.persistence.jpa.assemblers;

import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.assessment.domain.model.aggregates.Attempt;
import com.cicc.platform.assessment.domain.model.aggregates.Question;
import com.cicc.platform.assessment.infrastructure.persistence.jpa.entities.AssessmentPersistenceEntity;
import com.cicc.platform.assessment.infrastructure.persistence.jpa.entities.AttemptPersistenceEntity;
import com.cicc.platform.assessment.infrastructure.persistence.jpa.entities.QuestionPersistenceEntity;

/**
 * Persistence assemblers of the three aggregates of the assessment context.
 */
public final class AssessmentPersistenceAssembler {
    private AssessmentPersistenceAssembler() {
    }

    public static Assessment toDomain(AssessmentPersistenceEntity entity) {
        return Assessment.reconstitute(entity.getId(), entity.getTitle(), entity.getArea(), entity.getMinutes(),
                entity.getPassScore(), entity.getMaxAttempts());
    }

    public static AssessmentPersistenceEntity toPersistence(Assessment assessment) {
        var entity = new AssessmentPersistenceEntity();
        if (assessment.getId() != null) {
            entity.setId(assessment.getId());
        }
        entity.setTitle(assessment.getTitle());
        entity.setArea(assessment.getArea());
        entity.setMinutes(assessment.getMinutes());
        entity.setPassScore(assessment.getPassScore());
        entity.setMaxAttempts(assessment.getMaxAttempts());
        return entity;
    }

    public static Question toDomain(QuestionPersistenceEntity entity) {
        return Question.reconstitute(entity.getId(), entity.getAssessmentId(), entity.getText(), entity.getOptions(),
                entity.getCorrect(), entity.getExplanation());
    }

    public static QuestionPersistenceEntity toPersistence(Question question) {
        var entity = new QuestionPersistenceEntity();
        if (question.getId() != null) {
            entity.setId(question.getId());
        }
        entity.setAssessmentId(question.getAssessmentId());
        entity.setText(question.getText());
        entity.setOptions(question.getOptions());
        entity.setCorrect(question.getCorrect());
        entity.setExplanation(question.getExplanation());
        return entity;
    }

    public static Attempt toDomain(AttemptPersistenceEntity entity) {
        return Attempt.reconstitute(entity.getId(), entity.getUserId(), entity.getAssessmentId(), entity.getStartedAt(),
                entity.getDeadline(), entity.getAnswers(), entity.isFinished(), entity.getScore(), entity.getSnapshot());
    }

    public static AttemptPersistenceEntity toPersistence(Attempt attempt) {
        var entity = new AttemptPersistenceEntity();
        if (attempt.getId() != null) {
            entity.setId(attempt.getId());
        }
        entity.setUserId(attempt.getUserId());
        entity.setAssessmentId(attempt.getAssessmentId());
        entity.setOpenAssessmentId(attempt.isFinished() ? null : attempt.getAssessmentId());
        entity.setStartedAt(attempt.getStartedAt());
        entity.setDeadline(attempt.getDeadline());
        entity.setAnswers(attempt.getAnswers());
        entity.setFinished(attempt.isFinished());
        entity.setScore(attempt.getScore());
        entity.setSnapshot(attempt.getSnapshot());
        return entity;
    }
}
