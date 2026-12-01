package com.cicc.platform.library.domain.model.aggregates;

import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

import java.util.Date;

/**
 * Resource version aggregate root: a numbered version of a resource with notes and an optional
 * file. The number is unique for each resource.
 */
@Getter
public class ResourceVersion extends AbstractDomainAggregateRoot<ResourceVersion> {
    private Long id;
    private Long resourceId;
    private int number;
    private String notes;
    private String filePath;
    private String fileName;
    private String contentType;
    private Date createdAt;

    protected ResourceVersion() {
    }

    public ResourceVersion(Long resourceId, int number, String notes, String filePath, String fileName, String contentType) {
        this.resourceId = resourceId;
        this.number = number;
        this.notes = notes;
        this.filePath = filePath;
        this.fileName = fileName;
        this.contentType = contentType;
    }

    public static ResourceVersion reconstitute(Long id, Long resourceId, int number, String notes, String filePath,
                                               String fileName, String contentType, Date createdAt) {
        var version = new ResourceVersion(resourceId, number, notes, filePath, fileName, contentType);
        version.id = id;
        version.createdAt = createdAt;
        return version;
    }

    public boolean hasFile() {
        return filePath != null && !filePath.isBlank();
    }
}
