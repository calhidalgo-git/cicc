package com.cicc.platform.content.application.internal.queryservices;

import com.cicc.platform.content.application.queryservices.SectionPageQueryService;
import com.cicc.platform.content.domain.model.aggregates.SectionPage;
import com.cicc.platform.content.domain.model.queries.GetSectionPageBySlugQuery;
import com.cicc.platform.content.domain.model.queries.SearchSectionPagesQuery;
import com.cicc.platform.content.domain.repositories.SectionPageRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class SectionPageQueryServiceImpl implements SectionPageQueryService {
    private final SectionPageRepository sectionPageRepository;

    public SectionPageQueryServiceImpl(SectionPageRepository sectionPageRepository) {
        this.sectionPageRepository = sectionPageRepository;
    }

    @Override
    public Optional<SectionPage> handle(GetSectionPageBySlugQuery query) {
        return sectionPageRepository.findBySlug(query.slug());
    }

    @Override
    public List<SectionPage> handle(SearchSectionPagesQuery query) {
        if (query.text() == null || query.text().isBlank()) {
            return List.of();
        }
        // About 30 small pages: filtering in memory keeps the same rules as search_theory.
        return sectionPageRepository.findAll().stream()
                .filter(page -> query.slugs().contains(page.getSlug()))
                .filter(page -> !page.isEmpty())
                .filter(page -> page.contains(query.text().strip()))
                .toList();
    }
}
