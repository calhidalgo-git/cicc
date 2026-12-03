package com.cicc.platform.audit.application.queryservices;

import com.cicc.platform.audit.domain.model.aggregates.AuditRecord;
import com.cicc.platform.audit.domain.model.queries.GetRecentAuditRecordsQuery;

import java.util.List;

public interface AuditQueryService {
    List<AuditRecord> handle(GetRecentAuditRecordsQuery query);
}
