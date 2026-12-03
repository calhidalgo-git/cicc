package com.cicc.platform.assessment.domain.model.queries;

public record GetAssessmentByIdQuery(Long assessmentId) {
    public GetAssessmentByIdQuery {
        if (assessmentId == null || assessmentId <= 0) {
            throw new IllegalArgumentException("validation.assessment.id.positive");
        }
    }
}
