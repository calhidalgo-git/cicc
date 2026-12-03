package com.cicc.platform.library.infrastructure.persistence.jpa.entities;

import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "resource_versions")
@Getter
@Setter
@NoArgsConstructor
public class ResourceVersionPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Column(name = "resource_id", nullable = false)
    private Long resourceId;

    @Column(name = "number", nullable = false)
    private int number;

    @Column(name = "notes", nullable = false)
    private String notes;

    @Column(name = "file_path", length = 300)
    private String filePath;

    @Column(name = "file_name", length = 200)
    private String fileName;

    @Column(name = "content_type", length = 100)
    private String contentType;
}
