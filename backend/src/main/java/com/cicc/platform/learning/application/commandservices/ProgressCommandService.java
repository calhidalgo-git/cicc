package com.cicc.platform.learning.application.commandservices;

import com.cicc.platform.learning.domain.model.aggregates.Progress;
import com.cicc.platform.learning.domain.model.commands.CompleteLessonCommand;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;

/**
 * Application service contract for progress commands.
 */
public interface ProgressCommandService {
    /**
     * Marks a lesson as completed. When it was already completed it succeeds without a new record.
     */
    Result<Progress, ApplicationError> handle(CompleteLessonCommand command);
}
