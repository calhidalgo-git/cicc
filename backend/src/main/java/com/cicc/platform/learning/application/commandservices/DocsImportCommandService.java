package com.cicc.platform.learning.application.commandservices;

import com.cicc.platform.learning.domain.model.commands.ImportDocsCommand;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;

import java.util.List;

/**
 * Application service contract for importing the documentation of the area as learning paths.
 */
public interface DocsImportCommandService {
    /**
     * Creates the paths and lessons that are missing; with {@code update}, rewrites the existing
     * ones in place, so the progress of the people is kept. Everything or nothing.
     *
     * @param command import command
     * @return what was created, updated or skipped; or a validation error (manifest, source,
     *         reserved slugs, missing items, missing data key)
     */
    Result<ImportSummary, ApplicationError> handle(ImportDocsCommand command);

    /**
     * Result of an import.
     */
    record ImportSummary(int paths, int pathsUpdated, int lessons, int lessonsUpdated, int skipped,
                         int secrets, int assets, List<String> missingImages, int topics) {
    }
}
