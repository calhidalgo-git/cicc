package com.cicc.platform.learning.infrastructure.persistence.jpa.entities;

import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "lessons")
@Getter
@Setter
@NoArgsConstructor
public class LessonPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Column(name = "learning_path_id", nullable = false)
    private Long learningPathId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "body_html", nullable = false)
    private String bodyHtml;

    @Column(name = "body", nullable = false)
    private String body;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "official_key", length = 220)
    private String officialKey;
}
