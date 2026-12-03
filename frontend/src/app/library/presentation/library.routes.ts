import { Routes } from "@angular/router";

const resourceCatalog = () =>
  import("./components/resource-catalog/resource-catalog").then(
    (m) => m.ResourceCatalog,
  );
const resourceDetail = () =>
  import("./views/resource-detail/resource-detail").then(
    (m) => m.ResourceDetail,
  );

export const libraryRoutes: Routes = [
  {
    path: "videos",
    loadComponent: resourceCatalog,
    data: { kind: "Video" },
    title: "CICC · Videoteca",
  },
  {
    path: "links",
    loadComponent: resourceCatalog,
    data: { kind: "Enlace" },
    title: "CICC · Enlaces",
  },
  {
    path: "resources/:id",
    loadComponent: resourceDetail,
    title: "CICC · Recurso",
  },
];
