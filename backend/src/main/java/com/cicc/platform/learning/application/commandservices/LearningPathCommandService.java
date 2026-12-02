package com.cicc.platform.learning.application.commandservices;

import com.cicc.platform.learning.domain.model.commands.AssignLearningPathTopicCommand;
import com.cicc.platform.learning.domain.model.aggregates.LearningPath;
import com.cicc.platform.learning.domain.model.commands.CreateLearningPathCommand;
import com.cicc.platform.learning.domain.model.commands.SeedOfficialCoursesCommand;
import com.cicc.platform.learning.domain.model.commands.UpdateLearningPathCommand;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;

/**
 * Application service contract for learning path commands.
 */
public interface LearningPathCommandService {
    Result<LearningPath, ApplicationError> handle(CreateLearningPathCommand command);

    Result<LearningPath, ApplicationError> handle(UpdateLearningPathCommand command);

    /**
     * Places a path in a topic of the knowledge of the area (or takes it out).
     *
     * @return the path; NOT_FOUND, or a validation error when the topic is not a section of the library
     */
    Result<LearningPath, ApplicationError> handle(AssignLearningPathTopicCommand command);

    /**
     * Creates the official courses and lessons that are missing.
     *
     * @return how many paths and lessons were created, and the official lessons skipped because a
     *         lesson of your own uses their position
     */
    SeedSummary handle(SeedOfficialCoursesCommand command);

    /**
     * Result of seeding the official courses.
     */
    record SeedSummary(int paths, int lessons, java.util.List<String> occupied) {
    }
}
