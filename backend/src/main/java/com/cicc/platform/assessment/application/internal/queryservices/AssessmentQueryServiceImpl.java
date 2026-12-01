package com.cicc.platform.assessment.application.internal.queryservices;

import com.cicc.platform.assessment.application.queryservices.AssessmentQueryService;
import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.assessment.domain.model.aggregates.Question;
import com.cicc.platform.assessment.domain.model.queries.GetAllAssessmentsQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAllQuestionsQuery;
import com.cicc.platform.assessment.domain.model.queries.GetAssessmentByIdQuery;
import com.cicc.platform.assessment.domain.model.queries.GetQuestionsByAssessmentIdQuery;
import com.cicc.platform.assessment.domain.repositories.AssessmentRepository;
import com.cicc.platform.assessment.domain.repositories.QuestionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AssessmentQueryServiceImpl implements AssessmentQueryService {
    private final AssessmentRepository assessmentRepository;
    private final QuestionRepository questionRepository;

    public AssessmentQueryServiceImpl(AssessmentRepository assessmentRepository, QuestionRepository questionRepository) {
        this.assessmentRepository = assessmentRepository;
        this.questionRepository = questionRepository;
    }

    @Override
    public List<Assessment> handle(GetAllAssessmentsQuery query) {
        return assessmentRepository.findAll();
    }

    @Override
    public Optional<Assessment> handle(GetAssessmentByIdQuery query) {
        return assessmentRepository.findById(query.assessmentId());
    }

    @Override
    public List<Question> handle(GetQuestionsByAssessmentIdQuery query) {
        return questionRepository.findByAssessmentId(query.assessmentId());
    }

    @Override
    public List<Question> handle(GetAllQuestionsQuery query) {
        return questionRepository.findAll();
    }

    @Override
    public Map<Long, Long> countQuestionsByAssessment() {
        return questionRepository.countByAssessment();
    }
}
