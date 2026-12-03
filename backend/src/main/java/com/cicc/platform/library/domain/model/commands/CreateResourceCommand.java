package com.cicc.platform.library.domain.model.commands;

import com.cicc.platform.library.domain.model.valueobjects.ResourceArea;

/**
 * Create resource command.
 *
 * @param title the title, at most 200 characters
 * @param area Mainframe, Distribuido or Transversal
 * @param kind Documento, Video, Enlace or a module key; Documento when empty
 * @param description the description
 * @param url an optional http or https address
 * @param published whether participants see it
 * @param learningPathId the learning path it opens, or null
 */
public record CreateResourceCommand(String title, ResourceArea area, String kind, String description, String url,
                                    boolean published, Long learningPathId) {
    public CreateResourceCommand {
        if (area == null) {
            throw new IllegalArgumentException("validation.resource.area.unknown");
        }
        ResourceCommandRules.validate(title, kind, description, url);
    }
}
