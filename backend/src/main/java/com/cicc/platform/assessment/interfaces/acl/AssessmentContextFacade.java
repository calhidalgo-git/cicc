package com.cicc.platform.assessment.interfaces.acl;

import com.cicc.platform.assessment.application.queryservices.AssessmentQueryService;
import com.cicc.platform.assessment.application.queryservices.AttemptQueryService;
import com.cicc.platform.assessment.domain.model.queries.GetAllAssessmentsQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAttemptsByUserIdQuery;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Assessment context facade for the global search and the dashboard.
 */
@Service
public class AssessmentContextFacade {
    private final AssessmentQueryService assessmentQueryService;
    private final AttemptQueryService attemptQueryService;

    public AssessmentContextFacade(AssessmentQueryService assessmentQueryService, AttemptQueryService attemptQueryService) {
        this.assessmentQueryService = assessmentQueryService;
        this.attemptQueryService = attemptQueryService;
    }

    /**
     * Assessments whose title or area contains the text, ignoring case.
     */
    public List<AssessmentSummary> searchAssessments(String text) {
        var needle = text.toLowerCase(Locale.ROOT);
        return summaries().stream()
                .filter(summary -> summary.title().toLowerCase(Locale.ROOT).contains(needle)
                        || summary.area().toLowerCase(Locale.ROOT).contains(needle))
                .toList();
    }

    /**
     * Every assessment ordered by id, with its number of questions.
     */
    public List<AssessmentSummary> summaries() {
        Map<Long, Long> counts = assessmentQueryService.countQuestionsByAssessment();
        return assessmentQueryService.handle(new GetAllAssessmentsQuery()).stream()
                .map(assessment -> new AssessmentSummary(assessment.getId(), assessment.getTitle(), assessment.getArea(),
                        counts.getOrDefault(assessment.getId(), 0L)))
                .toList();
    }

    /**
     * Ids of the assessments the user passed in a finished attempt.
     */
    public List<Long> passedAssessmentIds(Long userId) {
        var passScores = new java.util.HashMap<Long, Integer>();
        assessmentQueryService.handle(new GetAllAssessmentsQuery())
                .forEach(assessment -> passScores.put(assessment.getId(), assessment.getPassScore()));
        return attemptQueryService.handle(new GetAttemptsByUserIdQuery(userId)).stream()
                .filter(attempt -> attempt.isFinished() && attempt.getScore() >= passScores.getOrDefault(attempt.getAssessmentId(), 101))
                .map(attempt -> attempt.getAssessmentId())
                .distinct()
                .toList();
    }

    public record AssessmentSummary(Long id, String title, String area, long questionCount) {
    }
}
