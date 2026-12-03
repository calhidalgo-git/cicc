import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AssessmentsStore } from './assessments.store';

const openAttempt = {
  id: 4,
  assessmentId: 3,
  assessmentTitle: 'Evaluación de prueba',
  startedAt: '2026-12-03T10:00:00Z',
  deadline: '2026-12-03T10:20:00Z',
  finished: false,
  score: null,
  passed: null,
  questions: [{ id: 11, text: 'Pregunta', options: ['Opción A', 'Opción B'] }],
  answers: {},
  results: [],
};

const finishedAttempt = {
  ...openAttempt,
  finished: true,
  score: 100,
  passed: true,
  questions: [],
  answers: { '11': 1 },
  results: [
    {
      questionId: 11,
      text: 'Pregunta',
      options: ['Opción A', 'Opción B'],
      chosen: 1,
      correct: 1,
      correctOption: 'Opción B',
      explanation: '',
      right: true,
    },
  ],
};

describe('AssessmentsStore', () => {
  let store: AssessmentsStore;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    store = TestBed.inject(AssessmentsStore);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    vi.useRealTimers();
    http.verify();
  });

  it('loads the assessment catalogue and maps the attempt limits', () => {
    store.loadAssessments();
    const request = http.expectOne('/api/v1/assessments');
    expect(request.request.method).toBe('GET');
    request.flush([
      {
        id: 3,
        title: 'Evaluación de prueba',
        area: 'Mainframe',
        minutes: 20,
        passScore: 70,
        maxAttempts: 2,
        questionCount: 5,
        attemptsUsed: 1,
        attemptsLeft: 1,
        openAttemptId: null,
        passed: false,
        canStart: true,
      },
    ]);

    expect(store.assessments()[0].title).toBe('Evaluación de prueba');
    expect(store.assessments()[0].attemptsLeft).toBe(1);
    expect(store.loadingAssessments()).toBe(false);
  });

  it('autosaves the complete integer answer map after 800 ms', () => {
    vi.useFakeTimers();
    store.loadAttempt(openAttempt.id);
    http.expectOne('/api/v1/attempts/4').flush(openAttempt);

    store.setAnswer(11, 1);
    vi.advanceTimersByTime(799);
    expect(http.match('/api/v1/attempts/4/answers')).toHaveLength(0);

    vi.advanceTimersByTime(1);
    const request = http.expectOne('/api/v1/attempts/4/answers');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ '11': 1 });
    request.flush({ saved: true, at: '2026-12-03T10:01:00Z' });

    expect(store.saveStatus()).toBe('saved');
    expect(store.savedAt()).toBe('2026-12-03T10:01:00Z');
  });

  it('reloads a graded attempt and exposes the expired notice after a 409', () => {
    vi.useFakeTimers();
    store.loadAttempt(openAttempt.id);
    http.expectOne('/api/v1/attempts/4').flush(openAttempt);
    store.setAnswer(11, 1);
    vi.advanceTimersByTime(800);

    http.expectOne('/api/v1/attempts/4/answers').flush(
      { details: 'expired' },
      { status: 409, statusText: 'Conflict' },
    );
    http.expectOne('/api/v1/attempts/4').flush(finishedAttempt);

    expect(store.attempt()?.finished).toBe(true);
    expect(store.attempt()?.results[0].right).toBe(true);
    expect(store.attemptNotice()).toBe('expired');
  });

  it('saves the latest answers before submitting the attempt', () => {
    store.loadAttempt(openAttempt.id);
    http.expectOne('/api/v1/attempts/4').flush(openAttempt);
    store.setAnswer(11, 1);
    store.submitAttempt();

    const save = http.expectOne('/api/v1/attempts/4/answers');
    expect(save.request.body).toEqual({ '11': 1 });
    save.flush({ saved: true, at: '2026-12-03T10:01:00Z' });

    const submit = http.expectOne('/api/v1/attempts/4/submissions');
    expect(submit.request.method).toBe('POST');
    submit.flush(finishedAttempt);

    expect(store.attempt()?.finished).toBe(true);
    expect(store.submitting()).toBe(false);
  });

  it('clears user state and ignores responses from the previous session', () => {
    store.loadAssessments();
    const pending = http.expectOne('/api/v1/assessments');
    store.reset();
    pending.flush([
      {
        id: 3,
        title: 'Evaluación de prueba',
        area: 'Mainframe',
        minutes: 20,
        passScore: 70,
        maxAttempts: 0,
        questionCount: 1,
        attemptsUsed: 0,
        attemptsLeft: null,
        openAttemptId: null,
        passed: false,
        canStart: true,
      },
    ]);

    expect(store.assessments()).toEqual([]);
    expect(store.loadingAssessments()).toBe(false);
    expect(store.assessmentsError()).toBeNull();
  });
});
