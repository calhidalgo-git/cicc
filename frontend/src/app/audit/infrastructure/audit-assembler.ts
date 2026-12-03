import { AuditRecord } from '../domain/model/audit-record.entity';
import { AuditRecordResource } from './audit-response';

export class AuditAssembler {
  toAuditRecord(resource: AuditRecordResource): AuditRecord {
    return new AuditRecord({
      id: resource.id,
      username: resource.username ?? '',
      action: resource.action,
      createdAt: resource.createdAt,
    });
  }
}
