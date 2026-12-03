import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { Question } from '../domain/model/question.entity';
import { AssessmentsApi } from '../infrastructure/assessments-api';
import { AssessmentRequestResource, QuestionRequestResource } from '../infrastructure/assessment-responses';
import { problemDetail, problemDetailFromBlob, saveBlob } from '../../shared/infrastructure/file-download';
import { AssessmentsStore } from './assessments.store';

/** What the evaluator manages: the question bank, the assessments and the reports export. */
@Injectable({
  providedIn: 'root',
})
export class EvaluatorStore {
  readonly #api = inject(AssessmentsApi);
  readonly #assessments = inject(AssessmentsStore);
  #sessionGeneration = 0;

  readonly #questionsSignal = signal<Question[]>([]);
  readonly questions = this.#questionsSignal.asReadonly();
  readonly #loadingQuestionsSignal = signal(false);
  readonly loadingQuestions = this.#loadingQuestionsSignal.asReadonly();
  readonly #questionsErrorSignal = signal<string | null>(null);
  readonly questionsError = this.#questionsErrorSignal.asReadonly();

  readonly #savingSignal = signal(false);
  readonly saving = this.#savingSignal.asReadonly();
  readonly #formErrorSignal = signal<string | null>(null);
  /** Error of the open form: the `detail` of the API, or a translation key. */
  readonly formError = this.#formErrorSignal.asReadonly();

  readonly #busySignal = signal<'template' | 'import' | 'report' | null>(null);
  readonly busy = this.#busySignal.asReadonly();
  readonly #fileErrorSignal = signal<string | null>(null);
  readonly fileError = this.#fileErrorSignal.asReadonly();
  readonly #importedSignal = signal<number | null>(null);
  /** How many questions the last import created. */
  readonly imported = this.#importedSignal.asReadonly();

  loadQuestions(): void {
    const generation = this.#sessionGeneration;
    this.#loadingQuestionsSignal.set(true);
    this.#questionsErrorSignal.set(null);
    this.#api.getQuestions().subscribe({
      next: (questions) => {
        if (generation !== this.#sessionGeneration) return;
        this.#questionsSignal.set(questions);
        this.#loadingQuestionsSignal.set(false);
      },
      error: (error: HttpErrorResponse) => {
        if (generation !== this.#sessionGeneration) return;
        this.#questionsErrorSignal.set(this.#formatError(error, 'evaluator.error.load-questions'));
        this.#loadingQuestionsSignal.set(false);
      },
    });
  }

  clearFormError(): void {
    this.#formErrorSignal.set(null);
  }

  /** Creates the question in the assessment, or updates it when `questionId` is given. */
  saveQuestion(
    assessmentId: number,
    questionId: number | null,
    body: QuestionRequestResource,
    onSaved: () => void,
  ): void {
    if (this.#savingSignal()) return;
    const generation = this.#sessionGeneration;
    this.#savingSignal.set(true);
    this.#formErrorSignal.set(null);
    const request =
      questionId === null ? this.#api.createQuestion(assessmentId, body) : this.#api.updateQuestion(questionId, body);
    request.subscribe({
      next: (question) => {
        if (generation !== this.#sessionGeneration) return;
        this.#savingSignal.set(false);
        this.#questionsSignal.update((questions) =>
          questionId === null
            ? [...questions, question]
            : questions.map((item) => (item.id === question.id ? question : item)),
        );
        if (questionId === null) this.#assessments.loadAssessments();
        onSaved();
      },
      error: (error: HttpErrorResponse) => {
        if (generation !== this.#sessionGeneration) return;
        this.#savingSignal.set(false);
        this.#formErrorSignal.set(problemDetail(error) ?? this.#formatError(error, 'evaluator.error.save'));
      },
    });
  }

  /** Creates the assessment, or updates it when `assessmentId` is given; then reloads the catalog. */
  saveAssessment(assessmentId: number | null, body: AssessmentRequestResource, onSaved: () => void): void {
    if (this.#savingSignal()) return;
    const generation = this.#sessionGeneration;
    this.#savingSignal.set(true);
    this.#formErrorSignal.set(null);
    const request =
      assessmentId === null ? this.#api.createAssessment(body) : this.#api.updateAssessment(assessmentId, body);
    request.subscribe({
      next: () => {
        if (generation !== this.#sessionGeneration) return;
        this.#savingSignal.set(false);
        this.#assessments.loadAssessments();
        onSaved();
      },
      error: (error: HttpErrorResponse) => {
        if (generation !== this.#sessionGeneration) return;
        this.#savingSignal.set(false);
        this.#formErrorSignal.set(problemDetail(error) ?? this.#formatError(error, 'evaluator.error.save'));
      },
    });
  }

  downloadTemplate(): void {
    this.#download('template', this.#api.downloadQuestionTemplate(), 'plantilla-preguntas.xlsx');
  }

  exportAttempts(): void {
    this.#download('report', this.#api.exportAttempts(), 'reporte-cicc.xlsx');
  }

  /** Imports an Excel file. A 400 imports nothing and its reason comes in `detail`. */
  importQuestions(file: File): void {
    if (this.#busySignal() !== null) return;
    const generation = this.#sessionGeneration;
    this.#busySignal.set('import');
    this.#fileErrorSignal.set(null);
    this.#importedSignal.set(null);
    this.#api.importQuestions(file).subscribe({
      next: (result) => {
        if (generation !== this.#sessionGeneration) return;
        this.#busySignal.set(null);
        this.#importedSignal.set(result.imported);
        this.loadQuestions();
        this.#assessments.loadAssessments();
      },
      error: (error: HttpErrorResponse) => {
        if (generation !== this.#sessionGeneration) return;
        this.#busySignal.set(null);
        this.#fileErrorSignal.set(problemDetail(error) ?? this.#formatError(error, 'evaluator.error.import'));
      },
    });
  }

  reset(): void {
    this.#sessionGeneration += 1;
    this.#questionsSignal.set([]);
    this.#loadingQuestionsSignal.set(false);
    this.#questionsErrorSignal.set(null);
    this.#savingSignal.set(false);
    this.#formErrorSignal.set(null);
    this.#busySignal.set(null);
    this.#fileErrorSignal.set(null);
    this.#importedSignal.set(null);
  }

  #download(kind: 'template' | 'report', request: ReturnType<AssessmentsApi['exportAttempts']>, fileName: string): void {
    if (this.#busySignal() !== null) return;
    const generation = this.#sessionGeneration;
    this.#busySignal.set(kind);
    this.#fileErrorSignal.set(null);
    request.subscribe({
      next: (blob) => {
        if (generation !== this.#sessionGeneration) return;
        this.#busySignal.set(null);
        saveBlob(blob, fileName);
      },
      error: async (error: HttpErrorResponse) => {
        if (generation !== this.#sessionGeneration) return;
        this.#busySignal.set(null);
        this.#fileErrorSignal.set((await problemDetailFromBlob(error)) ?? this.#formatError(error, 'evaluator.error.download'));
      },
    });
  }

  #formatError(error: HttpErrorResponse, fallback: string): string {
    if (error.status === 403) return 'evaluator.error.forbidden';
    if (error.status === 404) return 'evaluator.error.not-found';
    return fallback;
  }
}
