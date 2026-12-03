package com.cicc.platform.assessment.domain.model.commands;

import java.util.List;

/**
 * Import questions command: rows already read from the spreadsheet. All or none are created.
 */
public record ImportQuestionsCommand(List<Row> rows) {
    public ImportQuestionsCommand {
        rows = List.copyOf(rows);
    }

    /**
     * A row of the template: assessment id, text, three options, correct index and explanation.
     *
     * @param number the row number in the sheet, for the error message
     */
    public record Row(int number, long assessmentId, String text, List<String> options, int correct, String explanation) {
    }
}
