package com.cicc.platform.learning.application.internal.commandservices;

import com.cicc.platform.learning.application.commandservices.LessonCommandService;
import com.cicc.platform.learning.domain.model.aggregates.Lesson;
import com.cicc.platform.learning.domain.model.commands.MoveLessonCommand;
import com.cicc.platform.learning.domain.model.commands.CreateLessonCommand;
import com.cicc.platform.learning.domain.model.commands.UpdateLessonCommand;
import com.cicc.platform.learning.domain.model.valueobjects.LearningPathId;
import com.cicc.platform.learning.domain.repositories.LearningPathRepository;
import com.cicc.platform.learning.domain.repositories.LessonRepository;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Lesson command service implementation. The position is unique in each path.
 */
@Service
@Slf4j
public class LessonCommandServiceImpl implements LessonCommandService {
    private final LessonRepository lessonRepository;
    private final LearningPathRepository learningPathRepository;

    public LessonCommandServiceImpl(LessonRepository lessonRepository, LearningPathRepository learningPathRepository) {
        this.lessonRepository = lessonRepository;
        this.learningPathRepository = learningPathRepository;
    }

    @Override
    public Result<Lesson, ApplicationError> handle(CreateLessonCommand command) {
        if (learningPathRepository.findById(command.learningPathId()).isEmpty()) {
            return Result.failure(ApplicationError.notFound("LearningPath", command.learningPathId().toString()));
        }
        var pathId = new LearningPathId(command.learningPathId());
        if (lessonRepository.existsByLearningPathIdAndPosition(pathId, command.position())) {
            return Result.failure(ApplicationError.conflict("Lesson", "Position %d is already used in this path".formatted(command.position())));
        }
        try {
            var lesson = new Lesson(pathId, command.title(), command.bodyHtml(), command.body(), command.position());
            return Result.success(lessonRepository.save(lesson));
        } catch (RuntimeException e) {
            log.error("Could not create lesson {}: {}", command.title(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("create-lesson", "The lesson could not be saved"));
        }
    }

    @Override
    public Result<Lesson, ApplicationError> handle(UpdateLessonCommand command) {
        var existing = lessonRepository.findById(command.lessonId());
        if (existing.isEmpty()) {
            return Result.failure(ApplicationError.notFound("Lesson", command.lessonId().toString()));
        }
        var lesson = existing.get();
        if (lessonRepository.existsByLearningPathIdAndPositionAndIdIsNot(lesson.getLearningPathId(), command.position(), lesson.getId())) {
            return Result.failure(ApplicationError.conflict("Lesson", "Position %d is already used in this path".formatted(command.position())));
        }
        try {
            return Result.success(lessonRepository.save(lesson.update(command.title(), command.bodyHtml(), command.body(), command.position())));
        } catch (RuntimeException e) {
            log.error("Could not update lesson {}: {}", command.lessonId(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("update-lesson", "The lesson could not be saved"));
        }
    }

    @Override
    public Result<Lesson, ApplicationError> handle(MoveLessonCommand command) {
        var existing = lessonRepository.findById(command.lessonId());
        if (existing.isEmpty()) {
            return Result.failure(ApplicationError.notFound("Lesson", command.lessonId().toString()));
        }
        if (learningPathRepository.findById(command.learningPathId()).isEmpty()) {
            return Result.failure(ApplicationError.notFound("LearningPath", command.learningPathId().toString()));
        }
        var lesson = existing.get();
        if (lesson.isOfficial()) {
            return Result.failure(ApplicationError.businessRuleViolation(
                    "official-lesson", "An official lesson stays in its course"));
        }
        var target = new LearningPathId(command.learningPathId());
        if (lessonRepository.existsByLearningPathIdAndPositionAndIdIsNot(target, command.position(), lesson.getId())) {
            return Result.failure(ApplicationError.conflict("Lesson", "Position %d is already used in this path".formatted(command.position())));
        }
        try {
            return Result.success(lessonRepository.save(lesson.moveTo(target, command.position())));
        } catch (RuntimeException e) {
            log.error("Could not move lesson {}: {}", command.lessonId(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("move-lesson", "The lesson could not be saved"));
        }
    }
}
