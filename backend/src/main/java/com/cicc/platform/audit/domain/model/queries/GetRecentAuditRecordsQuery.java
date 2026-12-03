package com.cicc.platform.audit.domain.model.queries;

/**
 * The most recent audit records, newest first.
 *
 * @param limit how many, between 1 and 500
 */
public record GetRecentAuditRecordsQuery(int limit) {
    public GetRecentAuditRecordsQuery {
        if (limit < 1 || limit > 500) {
            throw new IllegalArgumentException("validation.audit.limit.range");
        }
    }
}
