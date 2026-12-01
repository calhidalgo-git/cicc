package com.cicc.platform.library.domain.model.commands;

import com.cicc.platform.library.domain.model.valueobjects.ResourceArea;

/**
 * Update resource command. Same fields as {@link CreateResourceCommand}.
 */
public record UpdateResourceCommand(Long resourceId, String title, ResourceArea area, String kind, String description,
                                    String url, boolean published, Long learningPathId) {
    public UpdateResourceCommand {
        if (resourceId == null || resourceId <= 0) {
            throw new IllegalArgumentException("validation.resource.id.positive");
        }
        if (area == null) {
            throw new IllegalArgumentException("validation.resource.area.unknown");
        }
        ResourceCommandRules.validate(title, kind, description, url);
    }
}
