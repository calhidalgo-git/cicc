package com.cicc.platform.library.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Request to create or update a resource.
 */
@Schema(
    name = "ResourceRequest",
    description = "Resource of the library",
    example = "{\"title\": \"Checklist de pruebas de API\", \"area\": \"Distribuido\", \"kind\": \"Documento\", \"description\": \"Lista de control\", \"published\": true}"
)
public record CreateResourceResource(
    @Schema(description = "Title", example = "Checklist de pruebas de API")
    String title,

    @Schema(description = "Area", example = "Distribuido", allowableValues = {"Mainframe", "Distribuido", "Transversal"})
    String area,

    @Schema(description = "Documento, Video, Enlace or a module key (knowledge, glossary...); Documento when empty", example = "Documento")
    String kind,

    @Schema(description = "Description", example = "Lista de control")
    String description,

    @Schema(description = "Optional http or https address", example = "https://example.com/guia")
    String url,

    @Schema(description = "Whether participants see it; true when empty", example = "true")
    Boolean published,

    @Schema(description = "Learning path it opens, or null", example = "2")
    Long learningPathId
) {
}
