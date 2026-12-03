package com.cicc.platform.learning.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Request to update a learning path
 */
@Schema(
    name = "UpdateLearningPathRequest",
    description = "Request to update a learning path",
    example = "{\"title\": \"Pruebas de API\", \"area\": \"Distribuido\", \"description\": \"Ruta corta\", \"position\": 4}"
)
public record UpdateLearningPathResource(
    @Schema(description = "Title", example = "Pruebas de API")
    String title,

    @Schema(description = "Address; kept when empty. An official course cannot change it", example = "pruebas-de-api")
    String slug,

    @Schema(description = "Area", example = "Distribuido")
    String area,

    @Schema(description = "Description", example = "Ruta corta")
    String description,

    @Schema(description = "Introduction in HTML; it is sanitized", example = "<p>Bienvenida</p>")
    String introHtml,

    @Schema(description = "Order in listings", example = "4")
    Integer position
) {
}
