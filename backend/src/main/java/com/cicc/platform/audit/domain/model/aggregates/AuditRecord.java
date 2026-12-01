package com.cicc.platform.audit.domain.model.aggregates;

import com.cicc.platform.audit.domain.model.commands.RecordAuditCommand;
import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import lombok.Getter;

import java.util.Date;

/**
 * Audit record aggregate root: who did what and when.
 * <p>
 *     The user is kept by id and may be null when the account no longer exists, like
 *     {@code on_delete=SET_NULL} in Django. Records are never edited.
 * </p>
 */
@Getter
public class AuditRecord extends AbstractDomainAggregateRoot<AuditRecord> {
    private Long id;
    private Long userId;
    private String action;
    private Date createdAt;

    protected AuditRecord() {
    }

    public AuditRecord(RecordAuditCommand command) {
        this.userId = command.userId();
        this.action = command.action();
    }

    public static AuditRecord reconstitute(Long id, Long userId, String action, Date createdAt) {
        var record = new AuditRecord();
        record.id = id;
        record.userId = userId;
        record.action = action;
        record.createdAt = createdAt;
        return record;
    }
}
