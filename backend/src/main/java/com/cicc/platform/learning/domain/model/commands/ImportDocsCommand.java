package com.cicc.platform.learning.domain.model.commands;

import java.nio.file.Path;

/**
 * Command to import the documentation of the area as learning paths, like {@code import_docs} in Django.
 *
 * @param manifestPath the JSON manifest, outside the repository
 * @param source folder of the documents; null to use the {@code source} of the manifest
 * @param update true to rewrite the paths and lessons that already exist
 */
public record ImportDocsCommand(Path manifestPath, Path source, boolean update) {
    public ImportDocsCommand {
        if (manifestPath == null) {
            throw new IllegalArgumentException("Indica la ruta del manifiesto.");
        }
    }
}
