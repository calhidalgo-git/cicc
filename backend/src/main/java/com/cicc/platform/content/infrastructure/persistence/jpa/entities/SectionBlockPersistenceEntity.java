package com.cicc.platform.content.infrastructure.persistence.jpa.entities;

import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "section_blocks")
@Getter
@Setter
@NoArgsConstructor
public class SectionBlockPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "page_id", nullable = false)
    private SectionPagePersistenceEntity page;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "body_html", nullable = false)
    private String bodyHtml;

    @Column(name = "body", nullable = false)
    private String body;

    @Column(name = "position", nullable = false)
    private int position;
}
