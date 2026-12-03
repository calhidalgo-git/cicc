package com.cicc.platform.audit.domain.repositories;

import com.cicc.platform.audit.domain.model.aggregates.AuditRecord;

import java.util.List;

/**
 * Audit record repository port. There is no update or delete.
 */
public interface AuditRecordRepository {
    AuditRecord save(AuditRecord record);

    List<AuditRecord> findRecent(int limit);
}
