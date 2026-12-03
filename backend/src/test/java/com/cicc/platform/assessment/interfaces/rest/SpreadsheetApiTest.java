package com.cicc.platform.assessment.interfaces.rest;

import com.jayway.jsonpath.JsonPath;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static com.cicc.platform.support.ApiTestSupport.PASSWORD;
import static com.cicc.platform.support.ApiTestSupport.adminToken;
import static com.cicc.platform.support.ApiTestSupport.bearer;
import static com.cicc.platform.support.ApiTestSupport.nextNumber;
import static com.cicc.platform.support.ApiTestSupport.signIn;
import static com.cicc.platform.support.ApiTestSupport.tokenFor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Excel template, import and report, with the limits of Django and T07.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SpreadsheetApiTest {
    private static final List<Object> HEADERS = List.of("evaluacion_id", "pregunta", "opcion_a", "opcion_b", "opcion_c", "correcta_0_2", "explicacion");

    @Autowired
    private MockMvc mockMvc;

    private static byte[] workbook(List<List<Object>> rows) throws Exception {
        try (var workbook = new XSSFWorkbook()) {
            var sheet = workbook.createSheet();
            for (int r = 0; r < rows.size(); r++) {
                var row = sheet.createRow(r);
                for (int c = 0; c < rows.get(r).size(); c++) {
                    var value = rows.get(r).get(c);
                    if (value instanceof Number number) {
                        row.createCell(c).setCellValue(number.doubleValue());
                    } else {
                        row.createCell(c).setCellValue(value.toString());
                    }
                }
            }
            var out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private int createAssessment(String evaluator) throws Exception {
        var body = mockMvc.perform(post("/api/v1/assessments").header("Authorization", bearer(evaluator))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Importada %d\", \"area\": \"Mainframe\"}".formatted(nextNumber())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private int questionCount(String evaluator, int assessmentId) throws Exception {
        var body = mockMvc.perform(get("/api/v1/assessments/%d/questions".formatted(assessmentId)).header("Authorization", bearer(evaluator)))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<List<Object>>read(body, "$").size();
    }

    private void upload(String token, byte[] content, int expectedStatus) throws Exception {
        mockMvc.perform(multipart("/api/v1/question-imports")
                        .file(new MockMultipartFile("file", "preguntas.xlsx", "application/octet-stream", content))
                        .header("Authorization", bearer(token)))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void templateHasTheHeadersAndAnExampleRow() throws Exception {
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        var bytes = mockMvc.perform(get("/api/v1/question-imports/template").header("Authorization", bearer(evaluator)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            var sheet = workbook.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("evaluacion_id");
            assertThat(sheet.getRow(0).getCell(6).getStringCellValue()).isEqualTo("explicacion");
            assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).isEqualTo("¿Qué valida un smoke test?");
        }
    }

    @Test
    void validRowsAreImportedAndAudited() throws Exception {
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        var id = createAssessment(evaluator);
        var content = workbook(List.of(HEADERS,
                List.of(id, "¿Qué es regresión?", "Volver a probar", "Nada", "Otra", 0, "Detecta efectos"),
                List.of(id, "¿Qué es smoke?", "x", "Prueba breve", "y", 1, "Funciones críticas")));
        mockMvc.perform(multipart("/api/v1/question-imports")
                        .file(new MockMultipartFile("file", "preguntas.xlsx", "application/octet-stream", content))
                        .header("Authorization", bearer(evaluator)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imported").value(2));
        assertThat(questionCount(evaluator, id)).isEqualTo(2);
        mockMvc.perform(get("/api/v1/audit-records").header("Authorization", bearer(evaluator)))
                .andExpect(jsonPath("$[*].action").value(hasItem("Importación Excel: 2 preguntas")));
    }

    @Test
    void anInvalidRowImportsNothing() throws Exception {
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        var id = createAssessment(evaluator);
        upload(evaluator, workbook(List.of(HEADERS,
                List.of(id, "Bien", "a", "b", "c", 0, "x"),
                List.of(id, "Mal", "a", "b", "c", 5, "x"))), 400);
        upload(evaluator, workbook(List.of(HEADERS,
                List.of(id, "Bien", "a", "b", "c", 0, "x"),
                List.of(999999, "Evaluación inexistente", "a", "b", "c", 0, "x"))), 400);
        assertThat(questionCount(evaluator, id)).isZero();
    }

    @Test
    void wrongHeadersOrAFileThatIsNotAWorkbookAreRejected() throws Exception {
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        upload(evaluator, workbook(List.of(List.of("id", "texto"))), 400);
        upload(evaluator, "no es un libro".getBytes(), 400);
        mockMvc.perform(multipart("/api/v1/question-imports").header("Authorization", bearer(evaluator)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aFileThatUncompressesBeyondTheLimitIsRejected() throws Exception {
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("xl/worksheets/sheet1.xml"));
            var zeros = new byte[1024 * 1024];
            for (int i = 0; i < 25; i++) {
                zip.write(zeros);
            }
            zip.closeEntry();
        }
        assertThat(out.size()).isLessThan(2 * 1024 * 1024);
        mockMvc.perform(multipart("/api/v1/question-imports")
                        .file(new MockMultipartFile("file", "bomba.xlsx", "application/octet-stream", out.toByteArray()))
                        .header("Authorization", bearer(evaluator)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").value("The uncompressed content exceeds 20 MB"));
    }

    @Test
    void participantCannotImport() throws Exception {
        upload(tokenFor(mockMvc, "ROLE_PARTICIPANT"), workbook(List.of(HEADERS)), 403);
    }

    @Test
    void reportEscapesFormulasAndIsAudited() throws Exception {
        var evaluator = tokenFor(mockMvc, "ROLE_EVALUATOR");
        var id = createAssessment(evaluator);
        upload(evaluator, workbook(List.of(HEADERS, List.of(id, "Única", "a", "b", "c", 0, "x"))), 201);
        var username = "@cmd" + nextNumber();
        mockMvc.perform(post("/api/v1/users").header("Authorization", bearer(adminToken(mockMvc)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, PASSWORD)))
                .andExpect(status().isCreated());
        var participant = signIn(mockMvc, username, PASSWORD);
        var attempt = mockMvc.perform(post("/api/v1/assessments/%d/attempts".formatted(id)).header("Authorization", bearer(participant)))
                .andReturn().getResponse().getContentAsString();
        int attemptId = JsonPath.read(attempt, "$.id");
        mockMvc.perform(post("/api/v1/attempts/%d/submissions".formatted(attemptId)).header("Authorization", bearer(participant)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/reports/attempts").header("Authorization", bearer(participant)))
                .andExpect(status().isForbidden());
        var bytes = mockMvc.perform(get("/api/v1/reports/attempts").header("Authorization", bearer(evaluator)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            var sheet = workbook.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(4).getStringCellValue()).isEqualTo("Estado");
            var found = false;
            for (var row : sheet) {
                if (row.getCell(0).getStringCellValue().equals("'" + username)) {
                    found = true;
                    assertThat(row.getCell(4).getStringCellValue()).isEqualTo("Por reforzar");
                }
            }
            assertThat(found).isTrue();
        }
        mockMvc.perform(get("/api/v1/audit-records").header("Authorization", bearer(evaluator)))
                .andExpect(jsonPath("$[*].action").value(hasItem("Exportación reporte Excel")));
    }
}
