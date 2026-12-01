package com.cicc.platform.content.application.internal.eventhandlers;

import com.cicc.platform.content.application.commandservices.SectionPageCommandService;
import com.cicc.platform.content.domain.model.commands.SeedSectionPagesCommand;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

/**
 * Creates the missing empty theory pages at start-up, one per section of the menu.
 */
@Service
@Slf4j
public class SectionPagesSeedingEventHandler {
    private final SectionPageCommandService sectionPageCommandService;

    public SectionPagesSeedingEventHandler(SectionPageCommandService sectionPageCommandService) {
        this.sectionPageCommandService = sectionPageCommandService;
    }

    @EventListener
    public void on(ApplicationReadyEvent event) {
        var created = sectionPageCommandService.handle(new SeedSectionPagesCommand());
        log.info("Section pages: {} created", created);
    }
}
