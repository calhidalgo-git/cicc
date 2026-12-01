package com.cicc.platform.assessment.domain.model.aggregates;

import com.cicc.platform.assessment.domain.model.valueobjects.QuestionRules;
import com.cicc.platform.assessment.domain.model.valueobjects.QuestionSnapshot;
import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

import java.util.List;

/**
 * Question aggregate root: a multiple choice question of the bank of an assessment.
 */
@Getter
public class Question extends AbstractDomainAggregateRoot<Question> {
    private Long id;
    private Long assessmentId;
    private String text;
    private List<String> options;
    private int correct;
    private String explanation;

    protected Question() {
    }

    public Question(Long assessmentId, String text, List<String> options, int correct, String explanation) {
        QuestionRules.validate(text, options, correct, explanation);
        this.assessmentId = assessmentId;
        this.text = text;
        this.options = List.copyOf(options);
        this.correct = correct;
        this.explanation = explanation;
    }

    public static Question reconstitute(Long id, Long assessmentId, String text, List<String> options, int correct, String explanation) {
        var question = new Question();
        question.id = id;
        question.assessmentId = assessmentId;
        question.text = text;
        question.options = List.copyOf(options);
        question.correct = correct;
        question.explanation = explanation;
        return question;
    }

    public Question update(String text, List<String> options, int correct, String explanation) {
        QuestionRules.validate(text, options, correct, explanation);
        this.text = text;
        this.options = List.copyOf(options);
        this.correct = correct;
        this.explanation = explanation;
        return this;
    }

    public QuestionSnapshot snapshot() {
        return new QuestionSnapshot(id, text, options, correct, explanation);
    }
}
