package com.cicc.platform.content.application.commandservices;

import com.cicc.platform.content.domain.model.aggregates.SectionPage;
import com.cicc.platform.content.domain.model.commands.SeedSectionPagesCommand;
import com.cicc.platform.content.domain.model.commands.UpdateSectionPageCommand;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import com.cicc.platform.content.domain.model.commands.LoadSectionPagesCommand;

public interface SectionPageCommandService {
    /**
     * Replaces the theory of a section.
     *
     * @param command the update
     * @param userId who edits it
     */
    Result<SectionPage, ApplicationError> handle(UpdateSectionPageCommand command, Long userId);

    /**
     * Creates the missing empty pages.
     *
     * @return how many were created
     */
    int handle(SeedSectionPagesCommand command);

    /**
     * Loads the theory files, like load_pages in Django.
     *
     * @param command the files and whether to replace also the edited pages
     * @return what was loaded, kept or ignored
     */
    LoadSummary handle(LoadSectionPagesCommand command);

    /**
     * Result of loading the theory files.
     *
     * @param loaded pages written from a file
     * @param kept sections whose page was edited by the Editor and was not replaced
     * @param unknown files that are not a section of the menu
     */
    record LoadSummary(int loaded, java.util.List<String> kept, java.util.List<String> unknown) {
    }
}
