package com.cicc.platform.assessment.infrastructure.persistence.jpa.entities;

import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Entity
@Table(name = "questions")
@Getter
@Setter
@NoArgsConstructor
public class QuestionPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Column(name = "assessment_id", nullable = false)
    private Long assessmentId;

    @Column(name = "text", nullable = false)
    private String text;

    @Convert(converter = JsonConverters.StringList.class)
    @Column(name = "options", nullable = false)
    private List<String> options;

    @Column(name = "correct", nullable = false)
    private int correct;

    @Column(name = "explanation", nullable = false)
    private String explanation;
}
