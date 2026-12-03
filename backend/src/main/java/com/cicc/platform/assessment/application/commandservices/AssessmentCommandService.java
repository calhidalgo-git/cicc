package com.cicc.platform.assessment.application.commandservices;

import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.assessment.domain.model.aggregates.Question;
import com.cicc.platform.assessment.domain.model.commands.CreateAssessmentCommand;
import com.cicc.platform.assessment.domain.model.commands.CreateQuestionCommand;
import com.cicc.platform.assessment.domain.model.commands.ImportQuestionsCommand;
import com.cicc.platform.assessment.domain.model.commands.UpdateAssessmentCommand;
import com.cicc.platform.assessment.domain.model.commands.UpdateQuestionCommand;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;

public interface AssessmentCommandService {
    Result<Assessment, ApplicationError> handle(CreateAssessmentCommand command);

    Result<Assessment, ApplicationError> handle(UpdateAssessmentCommand command);

    Result<Question, ApplicationError> handle(CreateQuestionCommand command);

    Result<Question, ApplicationError> handle(UpdateQuestionCommand command);

    /**
     * Creates every question of the rows, or none.
     *
     * @return how many questions were created
     */
    Result<Integer, ApplicationError> handle(ImportQuestionsCommand command);
}
