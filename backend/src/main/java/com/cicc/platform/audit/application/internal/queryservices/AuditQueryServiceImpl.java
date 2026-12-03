package com.cicc.platform.audit.application.internal.queryservices;

import com.cicc.platform.audit.application.queryservices.AuditQueryService;
import com.cicc.platform.audit.domain.model.aggregates.AuditRecord;
import com.cicc.platform.audit.domain.model.queries.GetRecentAuditRecordsQuery;
import com.cicc.platform.audit.domain.repositories.AuditRecordRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuditQueryServiceImpl implements AuditQueryService {
    private final AuditRecordRepository auditRecordRepository;

    public AuditQueryServiceImpl(AuditRecordRepository auditRecordRepository) {
        this.auditRecordRepository = auditRecordRepository;
    }

    @Override
    public List<AuditRecord> handle(GetRecentAuditRecordsQuery query) {
        return auditRecordRepository.findRecent(query.limit());
    }
}
