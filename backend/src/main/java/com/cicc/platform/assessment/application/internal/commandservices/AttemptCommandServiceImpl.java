package com.cicc.platform.assessment.application.internal.commandservices;

import com.cicc.platform.assessment.application.commandservices.AttemptCommandService;
import com.cicc.platform.assessment.domain.model.aggregates.Attempt;
import com.cicc.platform.assessment.domain.model.commands.CloseExpiredAttemptsCommand;
import com.cicc.platform.assessment.domain.model.commands.FinishAttemptCommand;
import com.cicc.platform.assessment.domain.model.commands.SaveAnswersCommand;
import com.cicc.platform.assessment.domain.model.commands.StartAttemptCommand;
import com.cicc.platform.assessment.domain.repositories.AssessmentRepository;
import com.cicc.platform.assessment.domain.repositories.AttemptRepository;
import com.cicc.platform.assessment.domain.repositories.QuestionRepository;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class AttemptCommandServiceImpl implements AttemptCommandService {
    private final AttemptRepository attemptRepository;
    private final AssessmentRepository assessmentRepository;
    private final QuestionRepository questionRepository;

    public AttemptCommandServiceImpl(AttemptRepository attemptRepository, AssessmentRepository assessmentRepository,
                                     QuestionRepository questionRepository) {
        this.attemptRepository = attemptRepository;
        this.assessmentRepository = assessmentRepository;
        this.questionRepository = questionRepository;
    }

    @Override
    public Result<StartedAttempt, ApplicationError> handle(StartAttemptCommand command) {
        var assessment = assessmentRepository.findById(command.assessmentId());
        if (assessment.isEmpty()) {
            return Result.failure(ApplicationError.notFound("Assessment", command.assessmentId().toString()));
        }
        var open = attemptRepository.findOpenByUserIdAndAssessmentId(command.userId(), command.assessmentId());
        if (open.isPresent()) {
            return Result.success(new StartedAttempt(open.get(), false));
        }
        var questions = questionRepository.findByAssessmentId(command.assessmentId());
        if (questions.isEmpty()) {
            return Result.failure(ApplicationError.validationError("assessment", "The assessment has no questions"));
        }
        var finished = attemptRepository.countFinishedByUserIdAndAssessmentId(command.userId(), command.assessmentId());
        if (!assessment.get().allowsAnotherAttempt(finished)) {
            return Result.failure(ApplicationError.forbidden("No attempts left for this assessment"));
        }
        try {
            var attempt = attemptRepository.save(Attempt.start(command.userId(), assessment.get(), questions, command.now()));
            return Result.success(new StartedAttempt(attempt, true));
        } catch (DataIntegrityViolationException e) {
            // Two starts at the same time: the unique constraint kept one open attempt (D9).
            return attemptRepository.findOpenByUserIdAndAssessmentId(command.userId(), command.assessmentId())
                    .<Result<StartedAttempt, ApplicationError>>map(existing -> Result.success(new StartedAttempt(existing, false)))
                    .orElseGet(() -> Result.failure(ApplicationError.unexpected("start-attempt", "The attempt could not be started")));
        }
    }

    @Override
    public Result<Attempt, ApplicationError> handle(SaveAnswersCommand command) {
        var found = ownAttempt(command.attemptId(), command.userId());
        if (found.isFailure()) {
            return found;
        }
        var attempt = ((Result.Success<Attempt, ApplicationError>) found).value();
        if (attempt.isFinished()) {
            return Result.failure(ApplicationError.conflict("Attempt", "closed"));
        }
        if (attempt.isExpired(command.now())) {
            attemptRepository.save(attempt.finish());
            return Result.failure(ApplicationError.conflict("Attempt", "expired"));
        }
        if (!attempt.acceptsAnswers(command.answers())) {
            return Result.failure(ApplicationError.validationError("answers", "Invalid answers"));
        }
        return Result.success(attemptRepository.save(attempt.saveAnswers(command.answers())));
    }

    @Override
    public Result<Attempt, ApplicationError> handle(FinishAttemptCommand command) {
        var found = ownAttempt(command.attemptId(), command.userId());
        if (found.isFailure()) {
            return found;
        }
        var attempt = ((Result.Success<Attempt, ApplicationError>) found).value();
        if (attempt.isFinished()) {
            return Result.success(attempt);
        }
        return Result.success(attemptRepository.save(attempt.finish()));
    }

    @Override
    public int handle(CloseExpiredAttemptsCommand command) {
        var expired = attemptRepository.findOpenWithDeadlineBefore(command.now());
        expired.forEach(attempt -> attemptRepository.save(attempt.finish()));
        if (!expired.isEmpty()) {
            log.info("Expired attempts closed: {}", expired.size());
        }
        return expired.size();
    }

    private Result<Attempt, ApplicationError> ownAttempt(Long attemptId, Long userId) {
        return attemptRepository.findById(attemptId)
                .filter(attempt -> attempt.isOwnedBy(userId))
                .<Result<Attempt, ApplicationError>>map(Result::success)
                .orElseGet(() -> Result.failure(ApplicationError.notFound("Attempt", attemptId.toString())));
    }
}
