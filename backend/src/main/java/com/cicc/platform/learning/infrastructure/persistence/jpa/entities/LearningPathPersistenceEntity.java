package com.cicc.platform.learning.infrastructure.persistence.jpa.entities;

import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "learning_paths")
@Getter
@Setter
@NoArgsConstructor
public class LearningPathPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Column(name = "slug", nullable = false, unique = true, length = 200)
    private String slug;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "area", nullable = false, length = 20)
    private String area;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "intro_html", nullable = false)
    private String introHtml;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "official", nullable = false)
    private boolean official;

    @Column(name = "topic", length = 50)
    private String topic;
}
