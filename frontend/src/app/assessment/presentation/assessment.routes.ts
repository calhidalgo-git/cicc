import { Routes } from "@angular/router";
import { permissionGuard } from "../../iam/presentation/guards/permission.guard";

const assessmentCatalog = () =>
  import("./views/assessment-catalog/assessment-catalog").then(
    (m) => m.AssessmentCatalog,
  );
const attemptView = () =>
  import("./views/attempt-view/attempt-view").then((m) => m.AttemptView);
const questionBank = () =>
  import("./views/question-bank/question-bank").then((m) => m.QuestionBank);
const reportsView = () =>
  import("./views/reports-view/reports-view").then((m) => m.ReportsView);
const resultsView = () =>
  import("./views/results-view/results-view").then((m) => m.ResultsView);

export const assessmentRoutes: Routes = [
  {
    path: "assessments",
    loadComponent: assessmentCatalog,
    title: "CICC · Evaluaciones",
  },
  {
    path: "attempts/:id",
    loadComponent: attemptView,
    title: "CICC · Evaluación",
  },
  {
    path: "results",
    loadComponent: resultsView,
    title: "CICC · Mis resultados",
  },
  {
    path: "questions",
    loadComponent: questionBank,
    canActivate: [permissionGuard("change_question")],
    title: "CICC · Banco de preguntas",
  },
  {
    path: "reports",
    loadComponent: reportsView,
    canActivate: [permissionGuard("view_reports")],
    title: "CICC · Reportes",
  },
];
