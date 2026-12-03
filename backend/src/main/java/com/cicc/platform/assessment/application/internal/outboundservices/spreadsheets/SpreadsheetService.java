package com.cicc.platform.assessment.application.internal.outboundservices.spreadsheets;

import com.cicc.platform.assessment.domain.model.commands.ImportQuestionsCommand;

import java.util.List;

/**
 * Outbound port: the Excel workbooks of the assessment context (hub/services/excel.py).
 */
public interface SpreadsheetService {
    List<String> HEADERS = List.of("evaluacion_id", "pregunta", "opcion_a", "opcion_b", "opcion_c", "correcta_0_2", "explicacion");

    /**
     * Template to import questions: the headers and one example row.
     *
     * @param exampleAssessmentId an assessment that exists, for the example row
     */
    byte[] questionTemplate(long exampleAssessmentId);

    /**
     * Reads the rows of an uploaded template.
     *
     * @throws SpreadsheetException when the file breaks a limit or a row is invalid
     */
    List<ImportQuestionsCommand.Row> readQuestions(byte[] workbook);

    /**
     * Report of the finished attempts. Text that could run as a formula is escaped.
     */
    byte[] attemptsReport(List<ReportRow> rows);

    record ReportRow(String username, String assessment, String area, double score, boolean passed) {
    }

    /**
     * The workbook cannot be imported. The message says why, for the person.
     */
    class SpreadsheetException extends RuntimeException {
        public SpreadsheetException(String message) {
            super(message);
        }
    }
}
