package com.cicc.platform.learning.application.internal.commandservices;

import com.cicc.platform.learning.application.commandservices.ProgressCommandService;
import com.cicc.platform.learning.domain.model.aggregates.Progress;
import com.cicc.platform.learning.domain.model.commands.CompleteLessonCommand;
import com.cicc.platform.learning.domain.repositories.LessonRepository;
import com.cicc.platform.learning.domain.repositories.ProgressRepository;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Progress command service implementation.
 */
@Service
@Slf4j
public class ProgressCommandServiceImpl implements ProgressCommandService {
    private final ProgressRepository progressRepository;
    private final LessonRepository lessonRepository;

    public ProgressCommandServiceImpl(ProgressRepository progressRepository, LessonRepository lessonRepository) {
        this.progressRepository = progressRepository;
        this.lessonRepository = lessonRepository;
    }

    @Override
    public Result<Progress, ApplicationError> handle(CompleteLessonCommand command) {
        if (lessonRepository.findById(command.lessonId().value()).isEmpty()) {
            return Result.failure(ApplicationError.notFound("Lesson", command.lessonId().value().toString()));
        }
        var progress = new Progress(command.userId(), command.lessonId());
        if (progressRepository.existsByUserIdAndLessonId(command.userId(), command.lessonId())) {
            return Result.success(progress);
        }
        try {
            return Result.success(progressRepository.save(progress));
        } catch (DataIntegrityViolationException e) {
            // Two requests at the same time: the unique constraint kept a single record.
            return Result.success(progress);
        } catch (RuntimeException e) {
            log.error("Could not save progress of lesson {}: {}", command.lessonId().value(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("complete-lesson", "The progress could not be saved"));
        }
    }
}
