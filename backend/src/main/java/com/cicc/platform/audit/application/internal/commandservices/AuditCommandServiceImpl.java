package com.cicc.platform.audit.application.internal.commandservices;

import com.cicc.platform.audit.application.commandservices.AuditCommandService;
import com.cicc.platform.audit.domain.model.aggregates.AuditRecord;
import com.cicc.platform.audit.domain.model.commands.RecordAuditCommand;
import com.cicc.platform.audit.domain.repositories.AuditRecordRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditCommandServiceImpl implements AuditCommandService {
    private final AuditRecordRepository auditRecordRepository;

    public AuditCommandServiceImpl(AuditRecordRepository auditRecordRepository) {
        this.auditRecordRepository = auditRecordRepository;
    }

    @Override
    public AuditRecord handle(RecordAuditCommand command) {
        return auditRecordRepository.save(new AuditRecord(command));
    }
}
