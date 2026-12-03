import { Routes } from "@angular/router";
import { permissionGuard } from "./guards/permission.guard";

const userManagement = () =>
  import("./views/user-management/user-management").then(
    (m) => m.UserManagement,
  );
const roleList = () =>
  import("./views/role-list/role-list").then((m) => m.RoleList);

export const iamRoutes: Routes = [
  {
    path: "users",
    loadComponent: userManagement,
    canActivate: [permissionGuard("manage_users")],
    title: "CICC · Usuarios",
  },
  {
    path: "roles",
    loadComponent: roleList,
    canActivate: [permissionGuard("manage_users")],
    title: "CICC · Roles y permisos",
  },
];
