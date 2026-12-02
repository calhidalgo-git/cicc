import { Routes } from '@angular/router';

const pathCatalog = () => import('./views/path-catalog/path-catalog').then((m) => m.PathCatalog);
const pathDetail = () => import('./views/path-detail/path-detail').then((m) => m.PathDetail);
const lessonView = () => import('./views/lesson-view/lesson-view').then((m) => m.LessonView);

export const learningRoutes: Routes = [
  { path: 'paths', loadComponent: pathCatalog, title: 'CICC · Rutas de aprendizaje' },
  { path: 'paths/:slug', loadComponent: pathDetail, title: 'CICC · Ruta de aprendizaje' },
  { path: 'paths/:slug/lessons/:position', loadComponent: lessonView, title: 'CICC · Lección' },
];
