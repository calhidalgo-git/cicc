import { Routes } from "@angular/router";
import { permissionGuard } from "../../iam/presentation/guards/permission.guard";

const auditLog = () =>
  import("./views/audit-log/audit-log").then((m) => m.AuditLog);

export const auditRoutes: Routes = [
  {
    path: "audit",
    loadComponent: auditLog,
    canActivate: [permissionGuard("view_audit")],
    title: "CICC · Auditoría",
  },
];
