package com.cicc.platform.content.interfaces.acl;

import com.cicc.platform.content.application.queryservices.SectionPageQueryService;
import com.cicc.platform.content.domain.model.queries.SearchSectionPagesQuery;
import com.cicc.platform.content.domain.model.valueobjects.Sections;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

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

    /**
     * The sections that hang from the library: the topics of the knowledge of the area.
     *
     * @return their slugs
     */
    public Set<String> knowledgeTopicSlugs() {
        return knowledgeTopics().stream().map(Topic::slug).collect(Collectors.toSet());
    }

    /**
     * The topics of the knowledge of the area, in menu order.
     *
     * @return slug and name of each one
     */
    public List<Topic> knowledgeTopics() {
        return Sections.all().stream()
                .filter(section -> "library".equals(section.parent()))
                .map(section -> new Topic(section.slug(), section.label()))
                .toList();
    }

    public record Topic(String slug, String label) {
    }

    public record TheoryMatch(String slug, String title) {
    }
}
