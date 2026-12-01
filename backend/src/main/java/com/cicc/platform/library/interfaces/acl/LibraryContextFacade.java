package com.cicc.platform.library.interfaces.acl;

import com.cicc.platform.library.application.queryservices.ResourceQueryService;
import com.cicc.platform.library.domain.model.aggregates.Resource;
import com.cicc.platform.library.domain.model.queries.GetResourcesQuery;
import com.cicc.platform.library.domain.model.valueobjects.ResourceArea;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * Library context facade for the global search and the dashboard.
 */
@Service
public class LibraryContextFacade {
    private final ResourceQueryService resourceQueryService;

    public LibraryContextFacade(ResourceQueryService resourceQueryService) {
        this.resourceQueryService = resourceQueryService;
    }

    /**
     * Published resources whose title, description or area contains the text.
     */
    public List<ResourceSummary> searchPublished(String text) {
        return toSummaries(resourceQueryService.handle(new GetResourcesQuery(text, null, null, false)));
    }

    public List<ResourceSummary> published() {
        return toSummaries(resourceQueryService.handle(new GetResourcesQuery(null, null, null, false)));
    }

    /**
     * Every resource, published or not, like the total of the Django dashboard.
     */
    public long countAll() {
        return resourceQueryService.handle(new GetResourcesQuery(null, null, null, true)).size();
    }

    /**
     * Areas with at least one published resource, in the order Mainframe, Distribuido, Transversal.
     */
    public List<String> areasWithPublishedResources() {
        var published = resourceQueryService.handle(new GetResourcesQuery(null, null, null, false));
        return Arrays.stream(ResourceArea.values())
                .filter(area -> published.stream().anyMatch(resource -> resource.getArea() == area))
                .map(ResourceArea::label)
                .toList();
    }

    private static List<ResourceSummary> toSummaries(List<Resource> resources) {
        return resources.stream()
                .map(resource -> new ResourceSummary(resource.getId(), resource.getTitle(), resource.getArea().label(),
                        resource.getKind(), resource.getDisplayKind(), resource.getLearningPathId()))
                .toList();
    }

    public record ResourceSummary(Long id, String title, String area, String kind, String displayKind, Long learningPathId) {
    }
}
