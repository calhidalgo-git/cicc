package com.cicc.platform.content.interfaces.acl;

import com.cicc.platform.content.application.queryservices.SectionPageQueryService;
import com.cicc.platform.content.domain.model.queries.SearchSectionPagesQuery;
import com.cicc.platform.content.domain.model.valueobjects.Sections;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * Content context facade: the global search finds theory only in the sections the person can open.
 */
@Service
public class ContentContextFacade {
    private final SectionPageQueryService sectionPageQueryService;

    public ContentContextFacade(SectionPageQueryService sectionPageQueryService) {
        this.sectionPageQueryService = sectionPageQueryService;
    }

    public List<TheoryMatch> searchTheory(String text, Collection<String> authorities) {
        var slugs = Sections.visibleTo(authorities).stream().map(section -> section.slug()).toList();
        return sectionPageQueryService.handle(new SearchSectionPagesQuery(text, slugs)).stream()
                .map(page -> new TheoryMatch(page.getSlug(), page.getTitle()))
                .toList();
    }

    public record TheoryMatch(String slug, String title) {
    }
}
