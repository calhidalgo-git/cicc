/** GET /api/v1/audit-records */
export interface AuditRecordResource {
  id: number;
  username: string | null;
  action: string;
  createdAt: string;
}
