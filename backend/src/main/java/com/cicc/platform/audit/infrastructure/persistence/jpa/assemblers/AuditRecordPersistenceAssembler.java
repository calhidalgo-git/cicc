package com.cicc.platform.audit.infrastructure.persistence.jpa.assemblers;

import com.cicc.platform.audit.domain.model.aggregates.AuditRecord;
import com.cicc.platform.audit.infrastructure.persistence.jpa.entities.AuditRecordPersistenceEntity;

public final class AuditRecordPersistenceAssembler {
    private AuditRecordPersistenceAssembler() {
    }

    public static AuditRecord toDomainFromPersistence(AuditRecordPersistenceEntity entity) {
        if (entity == null) return null;
        return AuditRecord.reconstitute(entity.getId(), entity.getUserId(), entity.getAction(), entity.getCreatedAt());
    }

    public static AuditRecordPersistenceEntity toPersistenceFromDomain(AuditRecord record) {
        if (record == null) return null;
        var entity = new AuditRecordPersistenceEntity();
        if (record.getId() != null) {
            entity.setId(record.getId());
        }
        entity.setUserId(record.getUserId());
        entity.setAction(record.getAction());
        return entity;
    }
}
