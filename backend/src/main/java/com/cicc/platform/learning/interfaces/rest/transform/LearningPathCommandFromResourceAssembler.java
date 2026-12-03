package com.cicc.platform.learning.interfaces.rest.transform;

import com.cicc.platform.learning.domain.model.commands.CreateLearningPathCommand;
import com.cicc.platform.learning.domain.model.commands.UpdateLearningPathCommand;
import com.cicc.platform.learning.interfaces.rest.resources.CreateLearningPathResource;
import com.cicc.platform.learning.interfaces.rest.resources.UpdateLearningPathResource;

public class LearningPathCommandFromResourceAssembler {
    public static CreateLearningPathCommand toCommandFromResource(CreateLearningPathResource resource) {
        return new CreateLearningPathCommand(resource.title(), resource.slug(), resource.area(), resource.description(),
                resource.introHtml(), resource.position() == null ? 0 : resource.position());
    }

    public static UpdateLearningPathCommand toCommandFromResource(Long learningPathId, UpdateLearningPathResource resource) {
        return new UpdateLearningPathCommand(learningPathId, resource.title(), resource.slug(), resource.area(),
                resource.description(), resource.introHtml(), resource.position() == null ? 0 : resource.position());
    }
}
