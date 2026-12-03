import { Routes } from '@angular/router';

const assessmentCatalog = () =>
  import('./views/assessment-catalog/assessment-catalog').then((m) => m.AssessmentCatalog);
const attemptView = () => import('./views/attempt-view/attempt-view').then((m) => m.AttemptView);
const resultsView = () => import('./views/results-view/results-view').then((m) => m.ResultsView);

export const assessmentRoutes: Routes = [
  { path: 'assessments', loadComponent: assessmentCatalog, title: 'CICC · Evaluaciones' },
  { path: 'attempts/:id', loadComponent: attemptView, title: 'CICC · Evaluación' },
  { path: 'results', loadComponent: resultsView, title: 'CICC · Mis resultados' },
];
