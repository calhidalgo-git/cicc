package com.cicc.platform.learning.application.internal.outboundservices.docs;

import com.cicc.platform.learning.domain.model.valueobjects.DocsManifest;

import java.nio.file.Path;

/**
 * Reads the manifest of the documentation.
 */
public interface DocsManifestReader {
    /**
     * @param manifestPath the JSON file
     * @return the manifest
     * @throws IllegalArgumentException when the file cannot be read or is not valid
     */
    DocsManifest read(Path manifestPath);
}
