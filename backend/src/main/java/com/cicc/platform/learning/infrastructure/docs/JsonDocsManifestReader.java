package com.cicc.platform.learning.infrastructure.docs;

import com.cicc.platform.learning.application.internal.outboundservices.docs.DocsManifestReader;
import com.cicc.platform.learning.domain.model.valueobjects.DocsManifest;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Reads the JSON manifest of the documentation (the same format as in Django).
 */
@Component
public class JsonDocsManifestReader implements DocsManifestReader {
    private final JsonMapper jsonMapper = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    @Override
    public DocsManifest read(Path manifestPath) {
        try {
            var text = Files.readString(manifestPath, StandardCharsets.UTF_8);
            if (text.startsWith("﻿")) {
                text = text.substring(1);
            }
            return jsonMapper.readValue(text, DocsManifest.class);
        } catch (IOException | JacksonException e) {
            var cause = e.getCause() instanceof IllegalArgumentException invalid ? invalid.getMessage() : e.getMessage();
            throw new IllegalArgumentException("No se pudo leer el manifiesto %s: %s".formatted(manifestPath, cause), e);
        }
    }
}
