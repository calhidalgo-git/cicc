package com.cicc.platform.assessment.infrastructure.spreadsheets;

import com.cicc.platform.assessment.application.internal.outboundservices.spreadsheets.SpreadsheetService;
import com.cicc.platform.assessment.domain.model.commands.ImportQuestionsCommand;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipInputStream;

/**
 * Excel workbooks with Apache POI, with the limits of Django and those of T07: 2 MB, 500
 * questions, at most 20 MB uncompressed and 200 entries in the file, and formulas escaped in the
 * report.
 */
@Service
public class PoiSpreadsheetService implements SpreadsheetService {
    static final int MAX_UPLOAD_BYTES = 2 * 1024 * 1024;
    static final long MAX_UNCOMPRESSED_BYTES = 20L * 1024 * 1024;
    static final int MAX_ZIP_ENTRIES = 200;
    static final int MAX_QUESTIONS = 500;

    @Override
    public byte[] questionTemplate(long exampleAssessmentId) {
        try (var workbook = new XSSFWorkbook()) {
            var sheet = workbook.createSheet();
            write(sheet.createRow(0), HEADERS.toArray());
            write(sheet.createRow(1), new Object[]{exampleAssessmentId, "¿Qué valida un smoke test?", "Flujo crítico",
                    "Color del logo", "Todos los casos", 0, "Verifica viabilidad básica."});
            return bytes(workbook);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public List<ImportQuestionsCommand.Row> readQuestions(byte[] content) {
        if (content == null || content.length == 0) {
            throw new SpreadsheetException("The file is empty");
        }
        if (content.length > MAX_UPLOAD_BYTES) {
            throw new SpreadsheetException("At most 2 MB");
        }
        checkCompression(content);
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            var sheet = workbook.getSheetAt(0);
            int rowCount = sheet.getLastRowNum() + 1;
            if (rowCount > MAX_QUESTIONS + 1) {
                throw new SpreadsheetException("At most 500 questions");
            }
            if (!HEADERS.equals(texts(sheet.getRow(0)))) {
                throw new SpreadsheetException("Wrong headers; use the template");
            }
            var rows = new ArrayList<ImportQuestionsCommand.Row>();
            for (int index = 1; index < rowCount; index++) {
                rows.add(readRow(sheet.getRow(index), index + 1));
            }
            return rows;
        } catch (SpreadsheetException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new SpreadsheetException("The file is not a valid workbook");
        }
    }

    @Override
    public byte[] attemptsReport(List<ReportRow> rows) {
        try (var workbook = new XSSFWorkbook()) {
            var sheet = workbook.createSheet();
            write(sheet.createRow(0), new Object[]{"Usuario", "Evaluación", "Área", "Puntaje", "Estado"});
            int index = 1;
            for (var row : rows) {
                write(sheet.createRow(index++), new Object[]{escape(row.username()), escape(row.assessment()), escape(row.area()),
                        row.score(), row.passed() ? "Aprobado" : "Por reforzar"});
            }
            return bytes(workbook);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Text that a spreadsheet would run as a formula gets a leading apostrophe (T07).
     */
    static String escape(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        char first = value.charAt(0);
        return first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r' ? "'" + value : value;
    }

    private static void checkCompression(byte[] content) {
        long total = 0;
        int entries = 0;
        var buffer = new byte[8192];
        try (var zip = new ZipInputStream(new ByteArrayInputStream(content))) {
            while (zip.getNextEntry() != null) {
                entries++;
                if (entries > MAX_ZIP_ENTRIES) {
                    throw new SpreadsheetException("The file has too many parts");
                }
                int read;
                while ((read = zip.read(buffer)) > 0) {
                    total += read;
                    if (total > MAX_UNCOMPRESSED_BYTES) {
                        throw new SpreadsheetException("The uncompressed content exceeds 20 MB");
                    }
                }
            }
        } catch (IOException e) {
            throw new SpreadsheetException("The file is not a valid workbook");
        }
        if (entries == 0) {
            throw new SpreadsheetException("The file is not a valid workbook");
        }
    }

    private static ImportQuestionsCommand.Row readRow(Row row, int number) {
        var invalid = new SpreadsheetException("Row %d: invalid data".formatted(number));
        if (row == null || row.getLastCellNum() > HEADERS.size()) {
            throw invalid;
        }
        var cells = new Cell[HEADERS.size()];
        for (int i = 0; i < cells.length; i++) {
            cells[i] = row.getCell(i);
            if (cells[i] == null || cells[i].getCellType() == CellType.BLANK) {
                throw invalid;
            }
        }
        var correctCell = cells[5];
        if (correctCell.getCellType() != CellType.NUMERIC || correctCell.getNumericCellValue() != Math.rint(correctCell.getNumericCellValue())) {
            throw invalid;
        }
        int correct = (int) correctCell.getNumericCellValue();
        if (correct < 0 || correct > 2) {
            throw invalid;
        }
        long assessmentId;
        try {
            assessmentId = cells[0].getCellType() == CellType.NUMERIC
                    ? (long) cells[0].getNumericCellValue()
                    : Long.parseLong(cells[0].getStringCellValue().strip());
        } catch (RuntimeException e) {
            throw invalid;
        }
        return new ImportQuestionsCommand.Row(number, assessmentId, text(cells[1]),
                List.of(text(cells[2]), text(cells[3]), text(cells[4])), correct, text(cells[6]));
    }

    private static List<String> texts(Row row) {
        var values = new ArrayList<String>();
        if (row == null) {
            return values;
        }
        for (int i = 0; i < row.getLastCellNum(); i++) {
            var cell = row.getCell(i);
            values.add(cell == null ? null : text(cell));
        }
        return values;
    }

    private static String text(Cell cell) {
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> cell.getNumericCellValue() == Math.rint(cell.getNumericCellValue())
                    ? String.valueOf((long) cell.getNumericCellValue())
                    : String.valueOf(cell.getNumericCellValue());
            case BOOLEAN -> cell.getBooleanCellValue() ? "True" : "False";
            case FORMULA -> cell.getCellFormula();
            default -> "";
        };
    }

    private static void write(Row row, Object[] values) {
        for (int i = 0; i < values.length; i++) {
            var cell = row.createCell(i);
            switch (values[i]) {
                case Number number -> cell.setCellValue(number.doubleValue());
                case null -> cell.setBlank();
                default -> cell.setCellValue(values[i].toString());
            }
        }
    }

    private static byte[] bytes(XSSFWorkbook workbook) throws IOException {
        var out = new ByteArrayOutputStream();
        workbook.write(out);
        return out.toByteArray();
    }
}
