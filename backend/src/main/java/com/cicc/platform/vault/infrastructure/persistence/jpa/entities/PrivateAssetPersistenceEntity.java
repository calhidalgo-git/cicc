package com.cicc.platform.vault.infrastructure.persistence.jpa.entities;

import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "private_assets")
@Getter
@Setter
@NoArgsConstructor
public class PrivateAssetPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Column(name = "asset_key", nullable = false, unique = true, length = 64)
    private String key;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "file_path", nullable = false, length = 300)
    private String filePath;

    @Column(name = "size", nullable = false)
    private long size;
}
