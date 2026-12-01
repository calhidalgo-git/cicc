package com.cicc.platform.assessment.domain.model.commands;

import com.cicc.platform.assessment.domain.model.valueobjects.QuestionRules;

import java.util.List;

public record CreateQuestionCommand(Long assessmentId, String text, List<String> options, Integer correct, String explanation) {
    public CreateQuestionCommand {
        if (assessmentId == null || assessmentId <= 0) {
            throw new IllegalArgumentException("validation.assessment.id.positive");
        }
        QuestionRules.validate(text, options, correct, explanation);
        options = List.copyOf(options);
    }
}
