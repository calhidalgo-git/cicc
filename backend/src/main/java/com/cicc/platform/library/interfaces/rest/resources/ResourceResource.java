package com.cicc.platform.library.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Resource card of the library.
 */
@Schema(
    name = "ResourceResponse",
    description = "Resource card of the library",
    example = "{\"id\": 3, \"title\": \"Introducción a DB2 para QA\", \"displayTitle\": \"Certificación de un Requerimiento\", \"area\": \"Mainframe\", \"kind\": \"Documento\", \"displayKind\": \"Documento\", \"learningPathSlug\": \"certificacion-requerimiento\", \"versionCount\": 1}"
)
public record ResourceResource(
    @Schema(description = "Identifier", example = "3")
    Long id,

    @Schema(description = "Title as stored", example = "Introducción a DB2 para QA")
    String title,

    @Schema(description = "Title to show: the learning path name when it opens one", example = "Certificación de un Requerimiento")
    String displayTitle,

    @Schema(description = "Area", example = "Mainframe")
    String area,

    @Schema(description = "Kind as stored", example = "glossary")
    String kind,

    @Schema(description = "Kind to show: the module name for module keys", example = "Glosario")
    String displayKind,

    @Schema(description = "Description", example = "Guía")
    String description,

    @Schema(description = "Address, or empty", example = "")
    String url,

    @Schema(description = "Whether participants see it", example = "true")
    boolean published,

    @Schema(description = "Learning path it opens, or null", example = "3")
    Long learningPathId,

    @Schema(description = "Slug of that learning path, so the frontend opens it", example = "certificacion-requerimiento")
    String learningPathSlug,

    @Schema(description = "Number of versions", example = "1")
    long versionCount
) {
}
