import { Injectable } from '@angular/core';
import { Observable, map } from 'rxjs';
import { BaseApi } from '../../shared/infrastructure/base-api';
import { environment } from '../../../environments/environment';
import { Assessment } from '../domain/model/assessment.entity';
import { Attempt } from '../domain/model/attempt.entity';
import { AttemptSummary } from '../domain/model/attempt-summary.entity';
import { AssessmentAssembler } from './assessment-assembler';
import {
  AssessmentResource,
  AttemptResource,
  AttemptSummaryResource,
  SavedAnswersResource,
} from './assessment-responses';

@Injectable({
  providedIn: 'root',
})
export class AssessmentsApi extends BaseApi {
  readonly #assembler = new AssessmentAssembler();
  readonly #assessments = `${environment.platformProviderApiBaseUrl}${environment.platformProviderAssessmentsEndpointPath}`;
  readonly #attempts = `${environment.platformProviderApiBaseUrl}${environment.platformProviderAttemptsEndpointPath}`;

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
}
