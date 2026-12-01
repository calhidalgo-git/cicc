package com.cicc.platform.library.domain.model.aggregates;

import com.cicc.platform.library.domain.model.commands.CreateResourceCommand;
import com.cicc.platform.library.domain.model.commands.UpdateResourceCommand;
import com.cicc.platform.library.domain.model.valueobjects.ResourceArea;
import com.cicc.platform.library.domain.model.valueobjects.ResourceKinds;
import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

/**
 * Resource aggregate root: a document, video, link or module card of the library.
 * <p>
 *     When {@code learningPathId} is set, the resource shows the name of that learning path and
 *     opens its theory (decision of Carlos, 21-11-2026): that is how the three courses looked from
 *     the library before T05. Only published resources are visible to participants.
 * </p>
 */
@Getter
public class Resource extends AbstractDomainAggregateRoot<Resource> {
    private Long id;
    private String title;
    private ResourceArea area;
    private String kind;
    private String description;
    private String url;
    private boolean published;
    private Long learningPathId;

    protected Resource() {
    }

    public Resource(CreateResourceCommand command) {
        apply(command.title(), command.area(), command.kind(), command.description(), command.url(), command.published(), command.learningPathId());
    }

    public static Resource reconstitute(Long id, String title, ResourceArea area, String kind, String description,
                                        String url, boolean published, Long learningPathId) {
        var resource = new Resource();
        resource.id = id;
        resource.title = title;
        resource.area = area;
        resource.kind = kind;
        resource.description = description;
        resource.url = url;
        resource.published = published;
        resource.learningPathId = learningPathId;
        return resource;
    }

    public Resource update(UpdateResourceCommand command) {
        apply(command.title(), command.area(), command.kind(), command.description(), command.url(), command.published(), command.learningPathId());
        return this;
    }

    public String getDisplayKind() {
        return ResourceKinds.displayName(kind);
    }

    private void apply(String title, ResourceArea area, String kind, String description, String url,
                       boolean published, Long learningPathId) {
        this.title = title;
        this.area = area;
        this.kind = kind == null || kind.isBlank() ? ResourceKinds.DOCUMENT : kind;
        this.description = description;
        this.url = url == null ? "" : url.strip();
        this.published = published;
        this.learningPathId = learningPathId;
    }
}
