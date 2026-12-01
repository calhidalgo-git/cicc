package com.cicc.platform.audit.application.commandservices;

import com.cicc.platform.audit.domain.model.aggregates.AuditRecord;
import com.cicc.platform.audit.domain.model.commands.RecordAuditCommand;

public interface AuditCommandService {
    AuditRecord handle(RecordAuditCommand command);
}
