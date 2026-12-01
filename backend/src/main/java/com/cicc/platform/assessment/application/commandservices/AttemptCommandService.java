package com.cicc.platform.assessment.application.commandservices;

import com.cicc.platform.assessment.domain.model.aggregates.Attempt;
import com.cicc.platform.assessment.domain.model.commands.CloseExpiredAttemptsCommand;
import com.cicc.platform.assessment.domain.model.commands.FinishAttemptCommand;
import com.cicc.platform.assessment.domain.model.commands.SaveAnswersCommand;
import com.cicc.platform.assessment.domain.model.commands.StartAttemptCommand;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;

public interface AttemptCommandService {
    /**
     * Starts an attempt, or returns the open one.
     */
    Result<StartedAttempt, ApplicationError> handle(StartAttemptCommand command);

    /**
     * Saves the answers. An expired attempt is graded and the result is a conflict with
     * details {@code expired}; a closed one gives a conflict with details {@code closed}.
     */
    Result<Attempt, ApplicationError> handle(SaveAnswersCommand command);

    Result<Attempt, ApplicationError> handle(FinishAttemptCommand command);

    /**
     * @return how many attempts were closed
     */
    int handle(CloseExpiredAttemptsCommand command);

    /**
     * The attempt and whether it was created now (false when the open one was returned).
     */
    record StartedAttempt(Attempt attempt, boolean created) {
    }
}
