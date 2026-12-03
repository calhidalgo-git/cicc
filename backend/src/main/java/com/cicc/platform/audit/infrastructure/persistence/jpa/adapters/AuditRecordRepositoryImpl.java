package com.cicc.platform.audit.infrastructure.persistence.jpa.adapters;

import com.cicc.platform.audit.domain.model.aggregates.AuditRecord;
import com.cicc.platform.audit.domain.repositories.AuditRecordRepository;
import com.cicc.platform.audit.infrastructure.persistence.jpa.assemblers.AuditRecordPersistenceAssembler;
import com.cicc.platform.audit.infrastructure.persistence.jpa.repositories.AuditRecordPersistenceRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class AuditRecordRepositoryImpl implements AuditRecordRepository {
    private final AuditRecordPersistenceRepository auditRecordPersistenceRepository;

    public AuditRecordRepositoryImpl(AuditRecordPersistenceRepository auditRecordPersistenceRepository) {
        this.auditRecordPersistenceRepository = auditRecordPersistenceRepository;
    }

    @Override
    public AuditRecord save(AuditRecord record) {
        var saved = auditRecordPersistenceRepository.save(AuditRecordPersistenceAssembler.toPersistenceFromDomain(record));
        return AuditRecordPersistenceAssembler.toDomainFromPersistence(saved);
    }

    @Override
    public List<AuditRecord> findRecent(int limit) {
        return auditRecordPersistenceRepository.findAllByOrderByCreatedAtDescIdDesc(PageRequest.of(0, limit)).stream()
                .map(AuditRecordPersistenceAssembler::toDomainFromPersistence)
                .toList();
    }
}
