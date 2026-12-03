import { HttpErrorResponse } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Assessment } from '../domain/model/assessment.entity';
import { Attempt } from '../domain/model/attempt.entity';
import { AttemptSummary } from '../domain/model/attempt-summary.entity';
import { AssessmentsApi } from '../infrastructure/assessments-api';

type AttemptNotice = 'expired' | 'closed' | null;
type SaveStatus = 'idle' | 'pending' | 'saving' | 'saved' | 'retrying' | 'error';

@Injectable({
  providedIn: 'root',
})
export class AssessmentsStore {
  readonly #api = inject(AssessmentsApi);
  readonly #router = inject(Router);
  #sessionGeneration = 0;
  #assessmentsRequestId = 0;
  #attemptRequestId = 0;
  #resultsRequestId = 0;
  #saveTimeout: ReturnType<typeof setTimeout> | null = null;
  #saveInFlight = false;
  #submissionRequested = false;
  #submissionNotice: AttemptNotice = null;
  #answerRevision = 0;
  #savedRevision = 0;

  readonly #assessmentsSignal = signal<Assessment[]>([]);
  readonly assessments = this.#assessmentsSignal.asReadonly();
  readonly #loadingAssessmentsSignal = signal(false);
  readonly loadingAssessments = this.#loadingAssessmentsSignal.asReadonly();
  readonly #assessmentsErrorSignal = signal<string | null>(null);
  readonly assessmentsError = this.#assessmentsErrorSignal.asReadonly();

  readonly #attemptSignal = signal<Attempt | null>(null);
  readonly attempt = this.#attemptSignal.asReadonly();
  readonly #loadingAttemptSignal = signal(false);
  readonly loadingAttempt = this.#loadingAttemptSignal.asReadonly();
  readonly #attemptErrorSignal = signal<string | null>(null);
  readonly attemptError = this.#attemptErrorSignal.asReadonly();
  readonly #attemptNoticeSignal = signal<AttemptNotice>(null);
  readonly attemptNotice = this.#attemptNoticeSignal.asReadonly();

  readonly #resultsSignal = signal<AttemptSummary[]>([]);
  readonly results = this.#resultsSignal.asReadonly();
  readonly #loadingResultsSignal = signal(false);
  readonly loadingResults = this.#loadingResultsSignal.asReadonly();
  readonly #resultsErrorSignal = signal<string | null>(null);
  readonly resultsError = this.#resultsErrorSignal.asReadonly();

  readonly #saveStatusSignal = signal<SaveStatus>('idle');
  readonly saveStatus = this.#saveStatusSignal.asReadonly();
  readonly #savedAtSignal = signal<string | null>(null);
  readonly savedAt = this.#savedAtSignal.asReadonly();
  readonly #saveErrorSignal = signal<string | null>(null);
  readonly saveError = this.#saveErrorSignal.asReadonly();
  readonly #submittingSignal = signal(false);
  readonly submitting = this.#submittingSignal.asReadonly();
  readonly #submissionErrorSignal = signal<string | null>(null);
  readonly submissionError = this.#submissionErrorSignal.asReadonly();
  readonly answeredCount = computed(() => {
    const attempt = this.#attemptSignal();
    return attempt ? Object.keys(attempt.answers).length : 0;
  });

  loadAssessments(): void {
    const generation = this.#sessionGeneration;
    const requestId = ++this.#assessmentsRequestId;
    this.#loadingAssessmentsSignal.set(true);
    this.#assessmentsErrorSignal.set(null);
    this.#api.getAssessments().subscribe({
      next: (assessments) => {
        if (!this.#isCurrentRequest(generation, requestId, this.#assessmentsRequestId)) return;
        this.#assessmentsSignal.set(assessments);
        this.#loadingAssessmentsSignal.set(false);
      },
      error: (error: HttpErrorResponse) => {
        if (!this.#isCurrentRequest(generation, requestId, this.#assessmentsRequestId)) return;
        this.#assessmentsErrorSignal.set(this.#formatError(error, 'assessment.error.load-assessments'));
        this.#loadingAssessmentsSignal.set(false);
      },
    });
  }

  startAttempt(assessmentId: number): void {
    if (!Number.isSafeInteger(assessmentId) || assessmentId < 1 || this.#loadingAttemptSignal()) return;
    const generation = this.#sessionGeneration;
    this.#loadingAttemptSignal.set(true);
    this.#attemptErrorSignal.set(null);
    this.#api.startAttempt(assessmentId).subscribe({
      next: (attempt) => {
        if (!this.#isCurrentSession(generation)) return;
        this.#initializeAttempt(attempt);
        this.#loadingAttemptSignal.set(false);
        void this.#router.navigate(['/attempts', attempt.id]);
      },
      error: (error: HttpErrorResponse) => {
        if (!this.#isCurrentSession(generation)) return;
        this.#attemptErrorSignal.set(this.#formatError(error, 'assessment.error.start-attempt'));
        this.#loadingAttemptSignal.set(false);
      },
    });
  }

  loadAttempt(attemptId: number, notice: AttemptNotice = null): void {
    if (!Number.isSafeInteger(attemptId) || attemptId < 1) {
      this.#attemptSignal.set(null);
      this.#attemptErrorSignal.set('assessment.error.not-found');
      this.#loadingAttemptSignal.set(false);
      return;
    }

    this.#cancelSaveTimeout();
    this.#saveInFlight = false;
    this.#submissionRequested = false;
    this.#submissionNotice = null;
    this.#submittingSignal.set(false);
    const generation = this.#sessionGeneration;
    const requestId = ++this.#attemptRequestId;
    this.#attemptSignal.set(null);
    this.#attemptNoticeSignal.set(notice);
    this.#attemptErrorSignal.set(null);
    this.#submissionErrorSignal.set(null);
    this.#resetSaveState();
    this.#loadingAttemptSignal.set(true);
    this.#api.getAttempt(attemptId).subscribe({
      next: (attempt) => {
        if (!this.#isCurrentRequest(generation, requestId, this.#attemptRequestId)) return;
        this.#initializeAttempt(attempt);
        this.#attemptNoticeSignal.set(notice);
        this.#loadingAttemptSignal.set(false);
      },
      error: (error: HttpErrorResponse) => {
        if (!this.#isCurrentRequest(generation, requestId, this.#attemptRequestId)) return;
        this.#attemptErrorSignal.set(this.#formatError(error, 'assessment.error.load-attempt'));
        this.#loadingAttemptSignal.set(false);
      },
    });
  }

  loadResults(): void {
    const generation = this.#sessionGeneration;
    const requestId = ++this.#resultsRequestId;
    this.#loadingResultsSignal.set(true);
    this.#resultsErrorSignal.set(null);
    this.#api.getResults().subscribe({
      next: (results) => {
        if (!this.#isCurrentRequest(generation, requestId, this.#resultsRequestId)) return;
        this.#resultsSignal.set(results);
        this.#loadingResultsSignal.set(false);
      },
      error: (error: HttpErrorResponse) => {
        if (!this.#isCurrentRequest(generation, requestId, this.#resultsRequestId)) return;
        this.#resultsErrorSignal.set(this.#formatError(error, 'assessment.error.load-results'));
        this.#loadingResultsSignal.set(false);
      },
    });
  }

  setAnswer(questionId: number, optionIndex: number): void {
    const attempt = this.#attemptSignal();
    if (!attempt || attempt.finished || this.#submittingSignal()) return;
    const question = attempt.questions.find((item) => item.id === questionId);
    if (!question || !Number.isSafeInteger(optionIndex) || optionIndex < 0 || optionIndex >= question.options.length) {
      return;
    }

    const answers = { ...attempt.answers, [String(questionId)]: optionIndex };
    this.#attemptSignal.set(attempt.withAnswers(answers));
    this.#answerRevision += 1;
    this.#saveStatusSignal.set('pending');
    this.#saveErrorSignal.set(null);
    this.#cancelSaveTimeout();
    this.#saveTimeout = setTimeout(() => this.#saveAnswers(), 800);
  }

  submitAttempt(automatic = false): void {
    const attempt = this.#attemptSignal();
    if (!attempt || attempt.finished || this.#submissionRequested || this.#submittingSignal()) return;

    this.#cancelSaveTimeout();
    this.#submissionRequested = true;
    this.#submissionNotice = automatic ? 'expired' : null;
    this.#submittingSignal.set(true);
    this.#submissionErrorSignal.set(null);
    if (this.#saveInFlight) return;
    if (this.#answerRevision > this.#savedRevision) {
      this.#saveAnswers();
      return;
    }
    this.#submitNow(attempt.id);
  }

  reset(): void {
    this.#sessionGeneration += 1;
    this.#assessmentsRequestId += 1;
    this.#attemptRequestId += 1;
    this.#resultsRequestId += 1;
    this.#cancelSaveTimeout();
    this.#saveInFlight = false;
    this.#submissionRequested = false;
    this.#submissionNotice = null;
    this.#assessmentsSignal.set([]);
    this.#loadingAssessmentsSignal.set(false);
    this.#assessmentsErrorSignal.set(null);
    this.#attemptSignal.set(null);
    this.#loadingAttemptSignal.set(false);
    this.#attemptErrorSignal.set(null);
    this.#attemptNoticeSignal.set(null);
    this.#resultsSignal.set([]);
    this.#loadingResultsSignal.set(false);
    this.#resultsErrorSignal.set(null);
    this.#resetSaveState();
    this.#submittingSignal.set(false);
    this.#submissionErrorSignal.set(null);
  }

  #saveAnswers(): void {
    const attempt = this.#attemptSignal();
    if (!attempt || attempt.finished || this.#saveInFlight) return;
    if (this.#answerRevision <= this.#savedRevision) {
      if (this.#submissionRequested) this.#submitNow(attempt.id);
      return;
    }

    this.#cancelSaveTimeout();
    this.#saveInFlight = true;
    this.#saveStatusSignal.set('saving');
    this.#saveErrorSignal.set(null);
    const generation = this.#sessionGeneration;
    const attemptId = attempt.id;
    const revision = this.#answerRevision;
    const answers = Object.fromEntries(
      Object.entries(attempt.answers).filter(([, answer]) => Number.isSafeInteger(answer)),
    );
    this.#api.saveAnswers(attemptId, answers).subscribe({
      next: (response) => {
        if (!this.#isCurrentSession(generation) || this.#attemptSignal()?.id !== attemptId) return;
        this.#saveInFlight = false;
        this.#savedRevision = revision;
        this.#savedAtSignal.set(response.at);
        if (this.#answerRevision > revision) {
          this.#saveStatusSignal.set('pending');
          if (this.#submissionRequested) this.#saveAnswers();
          else this.#scheduleSave(800);
          return;
        }
        this.#saveStatusSignal.set('saved');
        if (this.#submissionRequested) this.#submitNow(attemptId);
      },
      error: (error: HttpErrorResponse) => {
        if (!this.#isCurrentSession(generation) || this.#attemptSignal()?.id !== attemptId) return;
        this.#saveInFlight = false;
        const notice = this.#closedNotice(error);
        if (notice) {
          this.#recoverClosedAttempt(attemptId, notice);
          return;
        }
        if (error.status === 0 || error.status >= 500) {
          this.#saveStatusSignal.set('retrying');
          this.#scheduleSave(2000);
          return;
        }
        this.#saveStatusSignal.set('error');
        this.#saveErrorSignal.set(this.#formatError(error, 'assessment.error.save-answers'));
        this.#submissionRequested = false;
        this.#submittingSignal.set(false);
      },
    });
  }

  #submitNow(attemptId: number): void {
    if (!this.#submissionRequested || this.#saveInFlight) return;
    const generation = this.#sessionGeneration;
    const notice = this.#submissionNotice;
    this.#submissionRequested = false;
    this.#api.submitAttempt(attemptId).subscribe({
      next: (attempt) => {
        if (!this.#isCurrentSession(generation) || this.#attemptSignal()?.id !== attemptId) return;
        this.#initializeAttempt(attempt);
        this.#attemptNoticeSignal.set(notice);
        this.#submittingSignal.set(false);
      },
      error: (error: HttpErrorResponse) => {
        if (!this.#isCurrentSession(generation) || this.#attemptSignal()?.id !== attemptId) return;
        const closedNotice = this.#closedNotice(error);
        if (closedNotice) {
          this.#recoverClosedAttempt(attemptId, closedNotice);
          return;
        }
        this.#submissionErrorSignal.set(this.#formatError(error, 'assessment.error.submit-attempt'));
        this.#submittingSignal.set(false);
      },
    });
  }

  #recoverClosedAttempt(attemptId: number, notice: Exclude<AttemptNotice, null>): void {
    this.#submissionRequested = false;
    this.#submissionNotice = null;
    this.#submittingSignal.set(false);
    this.#saveStatusSignal.set('idle');
    this.#savedRevision = this.#answerRevision;
    this.loadAttempt(attemptId, notice);
  }

  #initializeAttempt(attempt: Attempt): void {
    this.#cancelSaveTimeout();
    this.#saveInFlight = false;
    this.#submissionRequested = false;
    this.#submissionNotice = null;
    this.#attemptSignal.set(attempt);
    this.#attemptNoticeSignal.set(null);
    this.#savedAtSignal.set(null);
    this.#saveErrorSignal.set(null);
    this.#submissionErrorSignal.set(null);
    this.#submittingSignal.set(false);
    this.#answerRevision = 0;
    this.#savedRevision = 0;
    this.#saveStatusSignal.set('idle');
  }

  #scheduleSave(delay: number): void {
    this.#cancelSaveTimeout();
    this.#saveTimeout = setTimeout(() => this.#saveAnswers(), delay);
  }

  #cancelSaveTimeout(): void {
    if (this.#saveTimeout === null) return;
    clearTimeout(this.#saveTimeout);
    this.#saveTimeout = null;
  }

  #resetSaveState(): void {
    this.#saveStatusSignal.set('idle');
    this.#savedAtSignal.set(null);
    this.#saveErrorSignal.set(null);
    this.#answerRevision = 0;
    this.#savedRevision = 0;
  }

  #closedNotice(error: HttpErrorResponse): AttemptNotice {
    if (error.status !== 409) return null;
    const details = (error.error as { details?: unknown } | null)?.details;
    return details === 'expired' || details === 'closed' ? details : 'closed';
  }

  #formatError(error: HttpErrorResponse, fallback: string): string {
    if (error.status === 403) return 'assessment.error.forbidden';
    if (error.status === 404) return 'assessment.error.not-found';
    return fallback;
  }

  #isCurrentRequest(generation: number, requestId: number, currentRequestId: number): boolean {
    return this.#isCurrentSession(generation) && requestId === currentRequestId;
  }

  #isCurrentSession(generation: number): boolean {
    return generation === this.#sessionGeneration;
  }
}
