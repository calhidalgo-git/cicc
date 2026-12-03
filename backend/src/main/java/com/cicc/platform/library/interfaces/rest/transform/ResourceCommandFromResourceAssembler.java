package com.cicc.platform.library.interfaces.rest.transform;

import com.cicc.platform.library.domain.model.commands.CreateResourceCommand;
import com.cicc.platform.library.domain.model.commands.UpdateResourceCommand;
import com.cicc.platform.library.domain.model.valueobjects.ResourceArea;
import com.cicc.platform.library.interfaces.rest.resources.CreateResourceResource;

public class ResourceCommandFromResourceAssembler {
    public static CreateResourceCommand toCommandFromResource(CreateResourceResource resource) {
        return new CreateResourceCommand(resource.title(), ResourceArea.fromLabel(resource.area()), resource.kind(),
                resource.description(), resource.url(), resource.published() == null || resource.published(),
                resource.learningPathId());
    }

    public static UpdateResourceCommand toCommandFromResource(Long resourceId, CreateResourceResource resource) {
        return new UpdateResourceCommand(resourceId, resource.title(), ResourceArea.fromLabel(resource.area()), resource.kind(),
                resource.description(), resource.url(), resource.published() == null || resource.published(),
                resource.learningPathId());
    }
}
