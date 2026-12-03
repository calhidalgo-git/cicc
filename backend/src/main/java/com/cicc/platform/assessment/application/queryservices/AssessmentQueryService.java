package com.cicc.platform.assessment.application.queryservices;

import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.assessment.domain.model.aggregates.Question;
import com.cicc.platform.assessment.domain.model.queries.GetAllAssessmentsQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAllQuestionsQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAssessmentByIdQuery;
import com.cicc.platform.assessment.domain.model.queries.GetQuestionsByAssessmentIdQuery;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface AssessmentQueryService {
    List<Assessment> handle(GetAllAssessmentsQuery query);

    Optional<Assessment> handle(GetAssessmentByIdQuery query);

    List<Question> handle(GetQuestionsByAssessmentIdQuery query);

    List<Question> handle(GetAllQuestionsQuery query);

    Map<Long, Long> countQuestionsByAssessment();
}
