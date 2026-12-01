package com.cicc.platform.assessment.domain.model.commands;

import com.cicc.platform.assessment.domain.model.valueobjects.QuestionRules;

import java.util.List;

public record UpdateQuestionCommand(Long questionId, String text, List<String> options, Integer correct, String explanation) {
    public UpdateQuestionCommand {
        if (questionId == null || questionId <= 0) {
            throw new IllegalArgumentException("validation.question.id.positive");
        }
        QuestionRules.validate(text, options, correct, explanation);
        options = List.copyOf(options);
    }
}
