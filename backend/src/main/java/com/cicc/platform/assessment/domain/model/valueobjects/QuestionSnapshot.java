package com.cicc.platform.assessment.domain.model.valueobjects;

import java.util.List;

/**
 * Copy of a question taken when the attempt starts (decision D8). The exam, the grade and the
 * results read only this copy, so editing the bank never changes an existing attempt.
 *
 * @param id the id of the question; the answers use it as text
 * @param text the statement
 * @param options the options, at least two
 * @param correct the index of the correct option
 * @param explanation shown in the results
 */
public record QuestionSnapshot(Long id, String text, List<String> options, int correct, String explanation) {
    public QuestionSnapshot {
        options = List.copyOf(options);
    }
}
