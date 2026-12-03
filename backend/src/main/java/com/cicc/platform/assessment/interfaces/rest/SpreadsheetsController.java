package com.cicc.platform.assessment.interfaces.rest;

import com.cicc.platform.assessment.application.commandservices.AssessmentCommandService;
import com.cicc.platform.assessment.application.internal.outboundservices.spreadsheets.SpreadsheetService;
import com.cicc.platform.assessment.application.internal.outboundservices.spreadsheets.SpreadsheetService.ReportRow;
import com.cicc.platform.assessment.application.internal.outboundservices.spreadsheets.SpreadsheetService.SpreadsheetException;
import com.cicc.platform.assessment.application.queryservices.AssessmentQueryService;
import com.cicc.platform.assessment.application.queryservices.AttemptQueryService;
import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.assessment.domain.model.commands.ImportQuestionsCommand;
import com.cicc.platform.assessment.domain.model.queries.GetAllAssessmentsQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAllFinishedAttemptsQuery;
import com.cicc.platform.assessment.interfaces.rest.resources.QuestionImportResource;
import com.cicc.platform.audit.interfaces.acl.AuditContextFacade;
import com.cicc.platform.iam.interfaces.acl.IamContextFacade;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
import com.cicc.platform.shared.interfaces.rest.transform.ResponseEntityAssembler;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.web.multipart.MultipartFile;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Excel: template and import of questions, and the report of finished attempts.
 */
@RestController
@Tag(name = "Spreadsheets", description = "Excel template, question import and attempts report")
public class SpreadsheetsController {
    private static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final SpreadsheetService spreadsheetService;
    private final AssessmentCommandService assessmentCommandService;
    private final AssessmentQueryService assessmentQueryService;
    private final AttemptQueryService attemptQueryService;
    private final IamContextFacade iamContextFacade;
    private final AuditContextFacade auditContextFacade;

    public SpreadsheetsController(SpreadsheetService spreadsheetService, AssessmentCommandService assessmentCommandService,
                                  AssessmentQueryService assessmentQueryService, AttemptQueryService attemptQueryService,
                                  IamContextFacade iamContextFacade, AuditContextFacade auditContextFacade) {
        this.spreadsheetService = spreadsheetService;
        this.assessmentCommandService = assessmentCommandService;
        this.assessmentQueryService = assessmentQueryService;
        this.attemptQueryService = attemptQueryService;
        this.iamContextFacade = iamContextFacade;
        this.auditContextFacade = auditContextFacade;
    }

    @GetMapping(value = "/api/v1/question-imports/template", produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    @PreAuthorize("hasAuthority('add_question')")
    @Operation(summary = "Download the question template", description = "Headers and an example row with an assessment that exists. Requires add_question.",
            security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<byte[]> downloadTemplate() {
        var first = assessmentQueryService.handle(new GetAllAssessmentsQuery()).stream().map(Assessment::getId).findFirst().orElse(1L);
        return attachment(spreadsheetService.questionTemplate(first), "plantilla-preguntas.xlsx");
    }

    @PostMapping(value = "/api/v1/question-imports", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('add_question')")
    @Operation(summary = "Import questions from Excel",
            description = "Field file with the template. Every row is imported or none: at most 2 MB and 500 questions. Requires add_question.",
            security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Questions imported",
                    content = @Content(schema = @Schema(implementation = QuestionImportResource.class))),
            @ApiResponse(responseCode = "400", description = "Wrong format, headers, limits or a row with invalid data; nothing was imported"),
            @ApiResponse(responseCode = "403", description = "Forbidden - add_question permission required")
    })
    public ResponseEntity<?> importQuestions(@RequestParam("file") MultipartFile file, Authentication authentication,
                                             @RequestHeader(value = "Accept-Language", required = false) String acceptLanguage) throws IOException {
        java.util.List<ImportQuestionsCommand.Row> rows;
        try {
            rows = spreadsheetService.readQuestions(file.getBytes());
        } catch (SpreadsheetException e) {
            return ProblemDetailFromApplicationErrorAssembler.toResponseFromApplicationError(ApplicationError.validationError("file", e.getMessage()));
        }
        var result = assessmentCommandService.handle(new ImportQuestionsCommand(rows));
        if (result.isSuccess()) {
            auditContextFacade.record(authentication.getName(), "Importación Excel: %d preguntas".formatted(rows.size()));
        }
        return ResponseEntityAssembler.toResponseEntityFromResult(result, QuestionImportResource::new, HttpStatus.CREATED);
    }

    @GetMapping(value = "/api/v1/reports/attempts", produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    @PreAuthorize("hasAuthority('view_reports')")
    @Operation(summary = "Download the attempts report",
            description = "Every finished attempt with user, assessment, area, score and status. Recorded in the audit. Requires view_reports.",
            security = @SecurityRequirement(name = "bearerAuth"))
    public ResponseEntity<byte[]> downloadReport(Authentication authentication) {
        Map<Long, Assessment> assessments = assessmentQueryService.handle(new GetAllAssessmentsQuery()).stream()
                .collect(Collectors.toMap(Assessment::getId, Function.identity()));
        var usernames = new HashMap<Long, String>();
        var rows = attemptQueryService.handle(new GetAllFinishedAttemptsQuery()).stream()
                .filter(attempt -> assessments.containsKey(attempt.getAssessmentId()))
                .map(attempt -> {
                    var assessment = assessments.get(attempt.getAssessmentId());
                    var username = usernames.computeIfAbsent(attempt.getUserId(), iamContextFacade::fetchUsernameByUserId);
                    return new ReportRow(username, assessment.getTitle(), assessment.getArea(), attempt.getScore(),
                            assessment.isPassedWith(attempt.getScore()));
                })
                .toList();
        auditContextFacade.record(authentication.getName(), "Exportación reporte Excel");
        return attachment(spreadsheetService.attemptsReport(rows), "reporte-cicc.xlsx");
    }

    private static ResponseEntity<byte[]> attachment(byte[] content, String name) {
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name).build().toString())
                .body(content);
    }
}
