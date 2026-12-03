import { Routes } from '@angular/router';

const pathCatalog = () => import('./views/path-catalog/path-catalog').then((m) => m.PathCatalog);
const pathDetail = () => import('./views/path-detail/path-detail').then((m) => m.PathDetail);
const lessonView = () => import('./views/lesson-view/lesson-view').then((m) => m.LessonView);
const myLessons = () => import('./views/my-lessons/my-lessons').then((m) => m.MyLessons);

export const learningRoutes: Routes = [
  { path: 'lessons', loadComponent: myLessons, title: 'CICC · Mis lecciones' },
  { path: 'paths', loadComponent: pathCatalog, title: 'CICC · Rutas de aprendizaje' },
  { path: 'paths/:slug', loadComponent: pathDetail, title: 'CICC · Ruta de aprendizaje' },
  { path: 'paths/:slug/lessons/:position', loadComponent: lessonView, title: 'CICC · Lección' },
];
