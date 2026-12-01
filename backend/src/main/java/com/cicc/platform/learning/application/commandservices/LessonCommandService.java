package com.cicc.platform.learning.application.commandservices;

import com.cicc.platform.learning.domain.model.aggregates.Lesson;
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
}
