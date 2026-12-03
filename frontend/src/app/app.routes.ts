import { Routes } from "@angular/router";
import { authGuard } from "./iam/presentation/guards/auth.guard";

const signIn = () =>
  import("./iam/presentation/views/sign-in/sign-in").then((m) => m.SignIn);

const layout = () =>
  import("./shared/presentation/components/layout/layout").then(
    (m) => m.Layout,
  );

const overviewRoutes = () =>
  import("./overview/presentation/overview.routes").then(
    (m) => m.overviewRoutes,
  );

const learningRoutes = () =>
  import("./learning/presentation/learning.routes").then(
    (m) => m.learningRoutes,
  );

const libraryRoutes = () =>
  import("./library/presentation/library.routes").then((m) => m.libraryRoutes);

const assessmentRoutes = () =>
  import("./assessment/presentation/assessment.routes").then(
    (m) => m.assessmentRoutes,
  );

const searchResults = () =>
  import("./search/presentation/views/search-results/search-results").then(
    (m) => m.SearchResultsView,
  );

const iamRoutes = () =>
  import("./iam/presentation/iam.routes").then((m) => m.iamRoutes);

const auditRoutes = () =>
  import("./audit/presentation/audit.routes").then((m) => m.auditRoutes);

const contentRoutes = () =>
  import("./content/presentation/content.routes").then((m) => m.contentRoutes);

const pageNotFound = () =>
  import("./shared/presentation/views/page-not-found/page-not-found").then(
    (m) => m.PageNotFound,
  );

const baseTitle = "CICC";

export const routes: Routes = [
  {
    path: "sign-in",
    loadComponent: signIn,
    title: `${baseTitle} · Iniciar sesión`,
  },
  { path: "p/:slug", redirectTo: "/:slug" },
  {
    path: "",
    loadComponent: layout,
    canActivate: [authGuard],
    children: [
      { path: "", loadChildren: overviewRoutes },
      {
        path: "not-found",
        loadComponent: pageNotFound,
        title: `${baseTitle} · Página no encontrada`,
      },
      {
        path: "forbidden",
        loadComponent: pageNotFound,
        data: { forbidden: true },
        title: `${baseTitle} · Sin permiso`,
      },
      { path: "", loadChildren: learningRoutes },
      { path: "", loadChildren: libraryRoutes },
      { path: "", loadChildren: assessmentRoutes },
      { path: "", loadChildren: iamRoutes },
      { path: "", loadChildren: auditRoutes },
      {
        path: "search",
        loadComponent: searchResults,
        title: `${baseTitle} · Búsqueda`,
      },
      { path: "", loadChildren: contentRoutes },
    ],
  },
  { path: "**", redirectTo: "/not-found" },
];
