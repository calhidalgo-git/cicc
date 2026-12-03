import { Routes } from "@angular/router";
import { permissionGuard } from "../../iam/presentation/guards/permission.guard";

const backups = () => import("./views/backups/backups").then((m) => m.Backups);
const dashboard = () =>
  import("./views/dashboard/dashboard").then((m) => m.Dashboard);

export const overviewRoutes: Routes = [
  {
    path: "dashboard",
    loadComponent: dashboard,
    title: "CICC · Vista general",
  },
  {
    path: "backups",
    loadComponent: backups,
    canActivate: [permissionGuard("export_backup")],
    title: "CICC · Respaldos",
  },
  { path: "", redirectTo: "dashboard", pathMatch: "full" },
];
