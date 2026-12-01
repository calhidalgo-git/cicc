package com.cicc.platform.assessment.infrastructure.persistence.jpa.entities;

import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "assessments")
@Getter
@Setter
@NoArgsConstructor
public class AssessmentPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "area", nullable = false, length = 20)
    private String area;

    @Column(name = "minutes", nullable = false)
    private int minutes;

    @Column(name = "pass_score", nullable = false)
    private int passScore;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts;
}
