package com.cicc.platform.learning.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Request to create a learning path
 */
@Schema(
    name = "CreateLearningPathRequest",
    description = "Request to create a learning path",
    example = "{\"title\": \"Pruebas de API\", \"area\": \"Distribuido\", \"description\": \"Ruta corta\", \"introHtml\": \"<p>Bienvenida</p>\", \"position\": 4}"
)
public record CreateLearningPathResource(
    @Schema(description = "Title", example = "Pruebas de API")
    String title,

    @Schema(description = "Address; generated from the title when empty", example = "pruebas-de-api")
    String slug,

    @Schema(description = "Area", example = "Distribuido")
    String area,

    @Schema(description = "Description shown in the catalog", example = "Ruta corta")
    String description,

    @Schema(description = "Introduction in HTML; it is sanitized", example = "<p>Bienvenida</p>")
    String introHtml,

    @Schema(description = "Order in listings", example = "4")
    Integer position
) {
}
