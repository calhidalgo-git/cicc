package com.cicc.platform.content.application.internal.commandservices;

import com.cicc.platform.content.application.commandservices.SectionPageCommandService;
import com.cicc.platform.content.domain.model.aggregates.SectionPage;
import com.cicc.platform.content.domain.model.commands.SeedSectionPagesCommand;
import com.cicc.platform.content.domain.model.commands.UpdateSectionPageCommand;
import com.cicc.platform.content.domain.model.valueobjects.Sections;
import com.cicc.platform.content.domain.repositories.SectionPageRepository;
import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.application.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class SectionPageCommandServiceImpl implements SectionPageCommandService {
    private final SectionPageRepository sectionPageRepository;

    public SectionPageCommandServiceImpl(SectionPageRepository sectionPageRepository) {
        this.sectionPageRepository = sectionPageRepository;
    }

    @Override
    public Result<SectionPage, ApplicationError> handle(UpdateSectionPageCommand command, Long userId) {
        if (Sections.bySlug(command.slug()).isEmpty()) {
            return Result.failure(ApplicationError.notFound("SectionPage", command.slug()));
        }
        var page = sectionPageRepository.findBySlug(command.slug())
                .orElseGet(() -> SectionPage.empty(command.slug(), Sections.bySlug(command.slug()).orElseThrow().label()));
        try {
            return Result.success(sectionPageRepository.save(page.edit(command, userId)));
        } catch (RuntimeException e) {
            log.error("Could not save the theory of {}: {}", command.slug(), e.getMessage());
            return Result.failure(ApplicationError.unexpected("update-section-page", "The theory could not be saved"));
        }
    }

    @Override
    public int handle(SeedSectionPagesCommand command) {
        int created = 0;
        for (var section : Sections.all()) {
            if (!sectionPageRepository.existsBySlug(section.slug())) {
                sectionPageRepository.save(SectionPage.empty(section.slug(), section.label()));
                created++;
            }
        }
        return created;
    }
}
