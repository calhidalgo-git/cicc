import { Routes } from '@angular/router';

const dashboard = () => import('./views/dashboard/dashboard').then((m) => m.Dashboard);

export const overviewRoutes: Routes = [
  { path: 'dashboard', loadComponent: dashboard, title: 'CICC · Vista general' },
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
];
