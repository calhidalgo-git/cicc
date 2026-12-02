package com.cicc.platform.learning.application.commandservices;

import com.cicc.platform.learning.domain.model.aggregates.Lesson;
import com.cicc.platform.learning.domain.model.commands.MoveLessonCommand;
import com.cicc.platform.learning.domain.model.commands.CreateLessonCommand;
import com.cicc.platform.learning.domain.model.commands.UpdateLessonCommand;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;

/**
 * Application service contract for lesson commands.
 */
public interface LessonCommandService {
    Result<Lesson, ApplicationError> handle(CreateLessonCommand command);

    Result<Lesson, ApplicationError> handle(UpdateLessonCommand command);

    /**
     * Moves a lesson to another path, with its progress.
     *
     * @return the moved lesson; NOT_FOUND for the lesson or the path, a business rule violation
     *         for an official lesson, or a conflict when the position is taken
     */
    Result<Lesson, ApplicationError> handle(MoveLessonCommand command);
}
