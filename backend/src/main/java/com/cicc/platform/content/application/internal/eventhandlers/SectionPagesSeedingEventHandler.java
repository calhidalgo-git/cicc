package com.cicc.platform.content.application.internal.eventhandlers;

import com.cicc.platform.content.application.commandservices.SectionPageCommandService;
import com.cicc.platform.content.domain.model.commands.SeedSectionPagesCommand;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import com.cicc.platform.content.application.internal.outboundservices.pages.PageFileSource;
import com.cicc.platform.content.domain.model.commands.LoadSectionPagesCommand;
import org.springframework.beans.factory.annotation.Value;

/**
 * Creates the missing empty theory pages at start-up, one per section of the menu.
 */
@Service
@Slf4j
public class SectionPagesSeedingEventHandler {
    private final SectionPageCommandService sectionPageCommandService;
    private final PageFileSource pageFileSource;
    private final boolean force;

    public SectionPagesSeedingEventHandler(
            SectionPageCommandService sectionPageCommandService,
            PageFileSource pageFileSource,
            @Value("${cicc.pages.force:false}") boolean force) {
        this.sectionPageCommandService = sectionPageCommandService;
        this.pageFileSource = pageFileSource;
        this.force = force;
    }

    @EventListener
    public void on(ApplicationReadyEvent event) {
        var created = sectionPageCommandService.handle(new SeedSectionPagesCommand());
        log.info("Section pages: {} created", created);
        var files = pageFileSource.files();
        if (files.isEmpty()) {
            return;
        }
        var summary = sectionPageCommandService.handle(
                new LoadSectionPagesCommand(files, force));
        summary.unknown().forEach(name -> log.warn("{}: no corresponde a ninguna opción del menú; se omite.", name));
        summary.kept().forEach(slug -> log.warn("{}: se conserva la edición del Editor (usa --cicc.pages.force=true).", slug));
        log.info("Section pages loaded from files: {}; kept: {}", summary.loaded(), summary.kept().size());
    }
}
