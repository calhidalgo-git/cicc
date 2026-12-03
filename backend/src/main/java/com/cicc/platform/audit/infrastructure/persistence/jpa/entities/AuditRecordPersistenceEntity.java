package com.cicc.platform.audit.infrastructure.persistence.jpa.entities;

import com.cicc.platform.shared.infrastructure.persistence.jpa.entities.AuditableAbstractPersistenceEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "audit_records")
@Getter
@Setter
@NoArgsConstructor
public class AuditRecordPersistenceEntity extends AuditableAbstractPersistenceEntity {
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "action", nullable = false, length = 200)
    private String action;
}
