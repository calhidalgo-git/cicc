package com.cicc.platform.content.application.commandservices;

import com.cicc.platform.content.domain.model.aggregates.SectionPage;
import com.cicc.platform.content.domain.model.commands.SeedSectionPagesCommand;
import com.cicc.platform.content.domain.model.commands.UpdateSectionPageCommand;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;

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
}
