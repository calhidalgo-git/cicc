import { Injectable } from '@angular/core';
import { Observable, map } from 'rxjs';
import { BaseApi } from '../../shared/infrastructure/base-api';
import { environment } from '../../../environments/environment';
import { Assessment } from '../domain/model/assessment.entity';
import { Attempt } from '../domain/model/attempt.entity';
import { AttemptSummary } from '../domain/model/attempt-summary.entity';
import { Question } from '../domain/model/question.entity';
import { AssessmentAssembler } from './assessment-assembler';
import {
  AssessmentRequestResource,
  AssessmentResource,
  AttemptResource,
  AttemptSummaryResource,
  QuestionImportResource,
  QuestionRequestResource,
  QuestionResource,
  SavedAnswersResource,
} from './assessment-responses';

@Injectable({
  providedIn: 'root',
})
export class AssessmentsApi extends BaseApi {
  readonly #assembler = new AssessmentAssembler();
  readonly #assessments = `${environment.platformProviderApiBaseUrl}${environment.platformProviderAssessmentsEndpointPath}`;
  readonly #attempts = `${environment.platformProviderApiBaseUrl}${environment.platformProviderAttemptsEndpointPath}`;
  readonly #questions = `${environment.platformProviderApiBaseUrl}${environment.platformProviderQuestionsEndpointPath}`;
  readonly #questionImports = `${environment.platformProviderApiBaseUrl}${environment.platformProviderQuestionImportsEndpointPath}`;
  readonly #reports = `${environment.platformProviderApiBaseUrl}${environment.platformProviderReportsEndpointPath}`;

  getAssessments(): Observable<Assessment[]> {
    return this.http
      .get<AssessmentResource[]>(this.#assessments)
      .pipe(map((resources) => resources.map((resource) => this.#assembler.toAssessment(resource))));
  }

  startAttempt(assessmentId: number): Observable<Attempt> {
    return this.http
      .post<AttemptResource>(`${this.#assessments}/${assessmentId}/attempts`, null)
      .pipe(map((resource) => this.#assembler.toAttempt(resource)));
  }

  getAttempt(attemptId: number): Observable<Attempt> {
    return this.http
      .get<AttemptResource>(`${this.#attempts}/${attemptId}`)
      .pipe(map((resource) => this.#assembler.toAttempt(resource)));
  }

  saveAnswers(attemptId: number, answers: Record<string, number>): Observable<SavedAnswersResource> {
    return this.http.put<SavedAnswersResource>(`${this.#attempts}/${attemptId}/answers`, answers);
  }

  submitAttempt(attemptId: number): Observable<Attempt> {
    return this.http
      .post<AttemptResource>(`${this.#attempts}/${attemptId}/submissions`, null)
      .pipe(map((resource) => this.#assembler.toAttempt(resource)));
  }

  getResults(): Observable<AttemptSummary[]> {
    return this.http
      .get<AttemptSummaryResource[]>(this.#attempts)
      .pipe(map((resources) => resources.map((resource) => this.#assembler.toAttemptSummary(resource))));
  }

  createAssessment(body: AssessmentRequestResource): Observable<Assessment> {
    return this.http
      .post<AssessmentResource>(this.#assessments, body)
      .pipe(map((resource) => this.#assembler.toAssessment(resource)));
  }

  updateAssessment(assessmentId: number, body: AssessmentRequestResource): Observable<Assessment> {
    return this.http
      .put<AssessmentResource>(`${this.#assessments}/${assessmentId}`, body)
      .pipe(map((resource) => this.#assembler.toAssessment(resource)));
  }

  getQuestions(): Observable<Question[]> {
    return this.http
      .get<QuestionResource[]>(this.#questions)
      .pipe(map((resources) => resources.map((resource) => this.#assembler.toQuestion(resource))));
  }

  createQuestion(assessmentId: number, body: QuestionRequestResource): Observable<Question> {
    return this.http
      .post<QuestionResource>(`${this.#assessments}/${assessmentId}/questions`, body)
      .pipe(map((resource) => this.#assembler.toQuestion(resource)));
  }

  updateQuestion(questionId: number, body: QuestionRequestResource): Observable<Question> {
    return this.http
      .put<QuestionResource>(`${this.#questions}/${questionId}`, body)
      .pipe(map((resource) => this.#assembler.toQuestion(resource)));
  }

  downloadQuestionTemplate(): Observable<Blob> {
    return this.http.get(`${this.#questionImports}/template`, { responseType: 'blob' });
  }

  importQuestions(file: File): Observable<QuestionImportResource> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<QuestionImportResource>(this.#questionImports, form);
  }

  exportAttempts(): Observable<Blob> {
    return this.http.get(`${this.#reports}/attempts`, { responseType: 'blob' });
  }
}
