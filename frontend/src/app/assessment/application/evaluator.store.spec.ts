import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { EvaluatorStore } from './evaluator.store';

const question = {
  id: 7,
  assessmentId: 3,
  assessmentTitle: 'Evaluación de prueba',
  text: '¿Qué valida una prueba de humo?',
  options: ['Lo básico', 'Todo'],
  correct: 0,
  explanation: 'Solo lo básico.',
};

describe('EvaluatorStore', () => {
  let store: EvaluatorStore;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    store = TestBed.inject(EvaluatorStore);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads the question bank with its correct option', () => {
    store.loadQuestions();
    http.expectOne('/api/v1/questions').flush([question]);

    expect(store.loadingQuestions()).toBe(false);
    expect(store.questions()[0].correctOption).toBe('Lo básico');
  });

  it('creates a question in its assessment, adds it to the bank and reloads the catalog', () => {
    const onSaved = vi.fn();
    store.saveQuestion(3, null, { text: 'Nueva', options: ['A', 'B'], correct: 1, explanation: '' }, onSaved);

    const request = http.expectOne('/api/v1/assessments/3/questions');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ text: 'Nueva', options: ['A', 'B'], correct: 1, explanation: '' });
    request.flush({ ...question, id: 8, text: 'Nueva' });
    http.expectOne('/api/v1/assessments').flush([]);

    expect(onSaved).toHaveBeenCalledOnce();
    expect(store.questions().map((item) => item.id)).toEqual([8]);
  });

  it('updates a question in place', () => {
    store.loadQuestions();
    http.expectOne('/api/v1/questions').flush([question]);

    store.saveQuestion(3, 7, { text: 'Editada', options: ['A', 'B'], correct: 1, explanation: '' }, () => {});
    const request = http.expectOne('/api/v1/questions/7');
    expect(request.request.method).toBe('PUT');
    request.flush({ ...question, text: 'Editada', correct: 1 });

    expect(store.questions()[0].text).toBe('Editada');
    expect(store.questions()[0].correctOption).toBe('Todo');
  });

  it('shows the detail of a 400 and keeps the form open', () => {
    const onSaved = vi.fn();
    store.saveQuestion(3, null, { text: 'x', options: ['A'], correct: 0, explanation: '' }, onSaved);
    http
      .expectOne('/api/v1/assessments/3/questions')
      .flush({ detail: 'Se necesitan al menos dos opciones.' }, { status: 400, statusText: 'Bad Request' });

    expect(onSaved).not.toHaveBeenCalled();
    expect(store.formError()).toBe('Se necesitan al menos dos opciones.');
    expect(store.saving()).toBe(false);
  });

  it('sends the Excel file as multipart and reports how many questions it created', () => {
    store.importQuestions(new File(['x'], 'preguntas.xlsx'));
    const request = http.expectOne('/api/v1/question-imports');
    expect(request.request.body instanceof FormData).toBe(true);
    expect((request.request.body as FormData).get('file')).toBeInstanceOf(File);
    request.flush({ imported: 12 });
    http.expectOne('/api/v1/questions').flush([]);
    http.expectOne('/api/v1/assessments').flush([]);

    expect(store.imported()).toBe(12);
    expect(store.busy()).toBeNull();
  });

  it('creates an assessment and reloads the catalog', () => {
    const onSaved = vi.fn();
    store.saveAssessment(null, { title: 'Nueva', area: 'Mainframe', minutes: 20, passScore: 70, maxAttempts: 0 }, onSaved);
    const request = http.expectOne('/api/v1/assessments');
    expect(request.request.method).toBe('POST');
    request.flush({ id: 9, title: 'Nueva' });
    http.expectOne('/api/v1/assessments').flush([]);

    expect(onSaved).toHaveBeenCalledOnce();
  });

  it('forgets the bank of the previous session on reset', () => {
    store.loadQuestions();
    http.expectOne('/api/v1/questions').flush([question]);
    store.reset();

    expect(store.questions()).toEqual([]);
  });
});
