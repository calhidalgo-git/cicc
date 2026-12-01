package com.cicc.platform.assessment.infrastructure.persistence.jpa.entities;

import com.cicc.platform.assessment.domain.model.valueobjects.QuestionSnapshot;
import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "attempts")
@Getter
@Setter
@NoArgsConstructor
public class AttemptPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "assessment_id", nullable = false)
    private Long assessmentId;

    /**
     * The assessment while the attempt is open, NULL once finished. UNIQUE(user_id,
     * open_assessment_id) keeps a single open attempt per person and assessment (D9) in
     * PostgreSQL and in H2, which has no partial indexes.
     */
    @Column(name = "open_assessment_id")
    private Long openAssessmentId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "deadline", nullable = false)
    private Instant deadline;

    @Convert(converter = JsonConverters.AnswerMap.class)
    @Column(name = "answers", nullable = false)
    private Map<String, Integer> answers;

    @Column(name = "finished", nullable = false)
    private boolean finished;

    @Column(name = "score", nullable = false)
    private double score;

    @Convert(converter = JsonConverters.Snapshot.class)
    @Column(name = "snapshot", nullable = false)
    private List<QuestionSnapshot> snapshot;
}
