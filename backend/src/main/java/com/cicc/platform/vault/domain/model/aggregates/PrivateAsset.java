package com.cicc.platform.vault.domain.model.aggregates;

import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

/**
 * Private asset aggregate root: an image or attachment of imported content, encrypted on disk.
 * {@code key} is the SHA-256 of the original content, so the same file is stored once.
 */
@Getter
public class PrivateAsset extends AbstractDomainAggregateRoot<PrivateAsset> {
    private Long id;
    private String key;
    private String contentType;
    private String filePath;
    private long size;

    protected PrivateAsset() {
    }

    public PrivateAsset(String key, String contentType, String filePath, long size) {
        if (key == null || !key.matches("^[0-9a-f]{64}$")) {
            throw new IllegalArgumentException("validation.private-asset.key.format");
        }
        this.key = key;
        this.contentType = contentType;
        this.filePath = filePath;
        this.size = size;
    }

    public static PrivateAsset reconstitute(Long id, String key, String contentType, String filePath, long size) {
        var asset = new PrivateAsset(key, contentType, filePath, size);
        asset.id = id;
        return asset;
    }
}
