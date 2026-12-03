package com.cicc.platform.assessment.application.internal.commandservices;

import com.cicc.platform.assessment.application.commandservices.AssessmentCommandService;
import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.assessment.domain.model.aggregates.Question;
import com.cicc.platform.assessment.domain.model.commands.CreateAssessmentCommand;
import com.cicc.platform.assessment.domain.model.commands.CreateQuestionCommand;
import com.cicc.platform.assessment.domain.model.commands.ImportQuestionsCommand;
import com.cicc.platform.assessment.domain.model.commands.UpdateAssessmentCommand;
import com.cicc.platform.assessment.domain.model.commands.UpdateQuestionCommand;
import com.cicc.platform.assessment.domain.repositories.AssessmentRepository;
import com.cicc.platform.assessment.domain.repositories.QuestionRepository;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

@Service
@Slf4j
public class AssessmentCommandServiceImpl implements AssessmentCommandService {
    private final AssessmentRepository assessmentRepository;
    private final QuestionRepository questionRepository;

    public AssessmentCommandServiceImpl(AssessmentRepository assessmentRepository, QuestionRepository questionRepository) {
        this.assessmentRepository = assessmentRepository;
        this.questionRepository = questionRepository;
    }

    @Override
    public Result<Assessment, ApplicationError> handle(CreateAssessmentCommand command) {
        try {
            return Result.success(assessmentRepository.save(new Assessment(command)));
        } catch (RuntimeException e) {
            log.error("Could not create assessment {}: {}", command.title(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("create-assessment", "The assessment could not be saved"));
        }
    }

    @Override
    public Result<Assessment, ApplicationError> handle(UpdateAssessmentCommand command) {
        var existing = assessmentRepository.findById(command.assessmentId());
        if (existing.isEmpty()) {
            return Result.failure(ApplicationError.notFound("Assessment", command.assessmentId().toString()));
        }
        return Result.success(assessmentRepository.save(existing.get().update(command)));
    }

    @Override
    public Result<Question, ApplicationError> handle(CreateQuestionCommand command) {
        if (assessmentRepository.findById(command.assessmentId()).isEmpty()) {
            return Result.failure(ApplicationError.notFound("Assessment", command.assessmentId().toString()));
        }
        var question = new Question(command.assessmentId(), command.text(), command.options(), command.correct(), command.explanation());
        return Result.success(questionRepository.save(question));
    }

    @Override
    public Result<Question, ApplicationError> handle(UpdateQuestionCommand command) {
        var existing = questionRepository.findById(command.questionId());
        if (existing.isEmpty()) {
            return Result.failure(ApplicationError.notFound("Question", command.questionId().toString()));
        }
        // Attempts keep their copy of the questions (D8): editing here never changes them.
        var question = existing.get().update(command.text(), command.options(), command.correct(), command.explanation());
        return Result.success(questionRepository.save(question));
    }

    @Override
    @Transactional
    public Result<Integer, ApplicationError> handle(ImportQuestionsCommand command) {
        for (var row : command.rows()) {
            if (assessmentRepository.findById(row.assessmentId()).isEmpty()) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return Result.failure(ApplicationError.validationError("file",
                        "Row %d: assessment %d does not exist".formatted(row.number(), row.assessmentId())));
            }
            try {
                questionRepository.save(new Question(row.assessmentId(), row.text(), row.options(), row.correct(), row.explanation()));
            } catch (IllegalArgumentException e) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return Result.failure(ApplicationError.validationError("file", "Row %d: invalid data".formatted(row.number())));
            }
        }
        return Result.success(command.rows().size());
    }
}
