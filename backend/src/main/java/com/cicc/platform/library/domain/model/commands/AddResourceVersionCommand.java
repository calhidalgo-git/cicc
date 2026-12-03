package com.cicc.platform.library.domain.model.commands;

/**
 * Add resource version command.
 *
 * @param resourceId the resource
 * @param number the version number; the next free one when null
 * @param notes what changed in this version
 * @param fileName the original name of the attached file, or null without file
 * @param contentType the media type of the file
 * @param content the bytes of the file, or null without file
 */
public record AddResourceVersionCommand(Long resourceId, Integer number, String notes, String fileName,
                                        String contentType, byte[] content) {
    public AddResourceVersionCommand {
        if (resourceId == null || resourceId <= 0) {
            throw new IllegalArgumentException("validation.resource.id.positive");
        }
        if (number != null && number < 0) {
            throw new IllegalArgumentException("validation.resource-version.number.negative");
        }
        if (notes == null || notes.isBlank()) {
            throw new IllegalArgumentException("validation.resource-version.notes.blank");
        }
    }

    public boolean hasFile() {
        return content != null && content.length > 0;
    }
}
