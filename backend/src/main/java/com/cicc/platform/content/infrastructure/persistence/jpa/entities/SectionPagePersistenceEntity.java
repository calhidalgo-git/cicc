package com.cicc.platform.content.infrastructure.persistence.jpa.entities;

import com.cicc.platform.content.domain.model.valueobjects.PageOrigin;
import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "section_pages")
@Getter
@Setter
@NoArgsConstructor
public class SectionPagePersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Column(name = "slug", nullable = false, unique = true, length = 50)
    private String slug;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "intro_html", nullable = false)
    private String introHtml;

    @Column(name = "intro", nullable = false)
    private String intro;

    @Enumerated(EnumType.STRING)
    @Column(name = "origin", nullable = false, length = 10)
    private PageOrigin origin;

    @Column(name = "source_hash", nullable = false, length = 64)
    private String sourceHash = "";

    @Column(name = "updated_by_user_id")
    private Long updatedByUserId;

    @OneToMany(mappedBy = "page", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("position ASC, id ASC")
    private List<SectionBlockPersistenceEntity> blocks = new ArrayList<>();
}
