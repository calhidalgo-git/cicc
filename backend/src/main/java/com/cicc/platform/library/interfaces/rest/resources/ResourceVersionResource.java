package com.cicc.platform.library.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Date;

/**
 * Version of a resource. The file, when there is one, is downloaded from
 * /api/v1/resource-versions/{id}/file.
 */
@Schema(name = "ResourceVersionResponse", description = "Version of a resource")
public record ResourceVersionResource(
    @Schema(description = "Identifier", example = "5")
    Long id,

    @Schema(description = "Version number", example = "2")
    int number,

    @Schema(description = "What changed", example = "Se agregan casos de borde")
    String notes,

    @Schema(description = "Whether it has a file to download", example = "true")
    boolean hasFile,

    @Schema(description = "Original name of the file", example = "checklist.pdf")
    String fileName,

    @Schema(description = "When it was added")
    Date createdAt
) {
}
