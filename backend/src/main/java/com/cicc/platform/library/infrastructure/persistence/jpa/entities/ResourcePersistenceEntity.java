package com.cicc.platform.library.infrastructure.persistence.jpa.entities;

import com.cicc.platform.library.domain.model.valueobjects.ResourceArea;
import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "resources")
@Getter
@Setter
@NoArgsConstructor
public class ResourcePersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Convert(converter = ResourceAreaConverter.class)
    @Column(name = "area", nullable = false, length = 20)
    private ResourceArea area;

    @Column(name = "kind", nullable = false, length = 20)
    private String kind;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "url", nullable = false, length = 200)
    private String url;

    @Column(name = "published", nullable = false)
    private boolean published;

    @Column(name = "learning_path_id")
    private Long learningPathId;
}
