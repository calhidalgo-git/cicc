package com.cicc.platform.content.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "SectionBlockResponse", description = "Block of theory",
        example = "{\"title\": \"Qué es un caso de prueba\", \"bodyHtml\": \"<p>Describe qué se verifica</p>\"}")
public record SectionBlockResource(
    @Schema(description = "Title", example = "Qué es un caso de prueba")
    String title,

    @Schema(description = "Content in safe HTML", example = "<p>Describe qué se verifica</p>")
    String bodyHtml
) {
}
