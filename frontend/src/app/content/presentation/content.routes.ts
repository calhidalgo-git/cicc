import { Routes } from "@angular/router";

const sectionPending = () =>
  import("./views/section-pending/section-pending").then(
    (m) => m.SectionPending,
  );

export const contentRoutes: Routes = [
  { path: ":slug", loadComponent: sectionPending },
];
