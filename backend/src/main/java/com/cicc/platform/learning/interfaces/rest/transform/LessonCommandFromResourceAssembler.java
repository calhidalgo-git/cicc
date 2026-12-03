package com.cicc.platform.learning.interfaces.rest.transform;

import com.cicc.platform.learning.domain.model.commands.CreateLessonCommand;
import com.cicc.platform.learning.domain.model.commands.UpdateLessonCommand;
import com.cicc.platform.learning.interfaces.rest.resources.CreateLessonResource;
import com.cicc.platform.learning.interfaces.rest.resources.UpdateLessonResource;

public class LessonCommandFromResourceAssembler {
    public static CreateLessonCommand toCommandFromResource(Long learningPathId, CreateLessonResource resource) {
        return new CreateLessonCommand(learningPathId, resource.title(), resource.bodyHtml(), resource.body(),
                resource.position() == null ? 0 : resource.position());
    }

    public static UpdateLessonCommand toCommandFromResource(Long lessonId, UpdateLessonResource resource) {
        return new UpdateLessonCommand(lessonId, resource.title(), resource.bodyHtml(), resource.body(),
                resource.position() == null ? 0 : resource.position());
    }
}
