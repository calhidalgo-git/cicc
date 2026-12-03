import { Routes } from "@angular/router";

const pathCatalog = () =>
  import("./views/path-catalog/path-catalog").then((m) => m.PathCatalog);
const pathDetail = () =>
  import("./views/path-detail/path-detail").then((m) => m.PathDetail);
const lessonView = () =>
  import("./views/lesson-view/lesson-view").then((m) => m.LessonView);
const myLessons = () =>
  import("./views/my-lessons/my-lessons").then((m) => m.MyLessons);
const library = () => import("./views/library/library").then((m) => m.Library);
const topicDetail = () =>
  import("./views/topic-detail/topic-detail").then((m) => m.TopicDetail);

export const learningRoutes: Routes = [
  { path: "library", loadComponent: library, title: "CICC · Biblioteca" },
  {
    path: "knowledge",
    loadComponent: topicDetail,
    title: "CICC · Conocimiento del área",
    data: { slug: "knowledge" },
  },
  {
    path: "environment",
    loadComponent: topicDetail,
    title: "CICC · Ambiente",
    data: { slug: "environment" },
  },
  {
    path: "mainframe",
    loadComponent: topicDetail,
    title: "CICC · Mainframe",
    data: { slug: "mainframe" },
  },
  {
    path: "distributed",
    loadComponent: topicDetail,
    title: "CICC · Distribuido",
    data: { slug: "distributed" },
  },
  {
    path: "lifecycle",
    loadComponent: topicDetail,
    title: "CICC · Ciclo de vida",
    data: { slug: "lifecycle" },
  },
  {
    path: "tools",
    loadComponent: topicDetail,
    title: "CICC · Herramientas QA / ClearQuest",
    data: { slug: "tools" },
  },
  {
    path: "procedures",
    loadComponent: topicDetail,
    title: "CICC · Procedimientos",
    data: { slug: "procedures" },
  },
  {
    path: "incidents",
    loadComponent: topicDetail,
    title: "CICC · Incidentes",
    data: { slug: "incidents" },
  },
  {
    path: "glossary",
    loadComponent: topicDetail,
    title: "CICC · Glosario",
    data: { slug: "glossary" },
  },
  {
    path: "components",
    loadComponent: topicDetail,
    title: "CICC · Mapa de componentes",
    data: { slug: "components" },
  },
  { path: "lessons", loadComponent: myLessons, title: "CICC · Mis lecciones" },
  {
    path: "paths",
    loadComponent: pathCatalog,
    title: "CICC · Rutas de aprendizaje",
  },
  {
    path: "paths/:slug",
    loadComponent: pathDetail,
    title: "CICC · Ruta de aprendizaje",
  },
  {
    path: "paths/:slug/lessons/:position",
    loadComponent: lessonView,
    title: "CICC · Lección",
  },
];
