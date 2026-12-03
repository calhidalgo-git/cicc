import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { LearningStore } from './learning.store';

const path = (slug: string, completedCount: number) => ({
  id: slug === 'ruta-a' ? 1 : 2,
  slug,
  title: `Ruta ${slug}`,
  area: 'Mainframe',
  description: 'Ruta ficticia',
  position: slug === 'ruta-a' ? 1 : 2,
  official: false,
  topic: 'mainframe',
  lessonCount: 2,
  completedCount,
  percent: completedCount * 50,
});

const lesson = (position: number, completed: boolean) => ({
  id: 10 + position,
  learningPathSlug: 'ruta-a',
  learningPathTitle: 'Ruta ruta-a',
  position,
  number: position,
  total: 2,
  title: `Lección ${position}`,
  bodyHtml: '<p>Texto ficticio</p>',
  body: 'Texto ficticio',
  completed,
  previousPosition: position === 1 ? null : 1,
  nextPosition: position === 1 ? 2 : null,
});

describe('LearningStore', () => {
  let store: LearningStore;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    store = TestBed.inject(LearningStore);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads the catalog in order and computes the total progress', () => {
    store.loadPaths();
    http.expectOne('/api/v1/learning-paths').flush([path('ruta-b', 0), path('ruta-a', 1)]);
    expect(store.paths().map((item) => item.slug)).toEqual(['ruta-a', 'ruta-b']);
    expect(store.pathsLoaded()).toBe(true);
    expect(store.totalPercent()).toBe(25);
  });

  it('loads all lessons with their path and completion state', () => {
    store.loadLessons();
    http.expectOne('/api/v1/lessons').flush([
      {
        id: 21,
        learningPathSlug: 'ruta-b',
        learningPathTitle: 'Ruta B',
        position: 2,
        title: 'Lección pendiente',
        completed: false,
      },
      {
        id: 11,
        learningPathSlug: 'ruta-a',
        learningPathTitle: 'Ruta A',
        position: 1,
        title: 'Lección completada',
        completed: true,
      },
    ]);

    expect(store.lessonsLoaded()).toBe(true);
    expect(store.lessons().map((item) => [item.learningPathSlug, item.position, item.completed])).toEqual([
      ['ruta-a', 1, true],
      ['ruta-b', 2, false],
    ]);
  });

  it('loads a lesson together with its path, and completing it updates lesson, path and catalog', () => {
    store.loadPaths();
    http.expectOne('/api/v1/learning-paths').flush([path('ruta-a', 0), path('ruta-b', 0)]);
    store.loadTopics();
    http.expectOne('/api/v1/knowledge-topics').flush([
      {
        slug: 'mainframe',
        label: 'Mainframe',
        courses: [
          {
            id: 1,
            slug: 'ruta-a',
            title: 'Ruta ruta-a',
            area: 'Mainframe',
            lessonCount: 2,
            completedCount: 0,
            percent: 0,
          },
        ],
        lessonCount: 2,
        completedCount: 0,
        percent: 0,
      },
    ]);

    store.loadLesson('ruta-a', 1);
    http.expectOne('/api/v1/learning-paths/ruta-a/lessons/1').flush(lesson(1, false));
    http.expectOne('/api/v1/learning-paths/ruta-a').flush({
      ...path('ruta-a', 0),
      introHtml: '',
      lessons: [
        { id: 12, position: 2, title: 'Lección 2', completed: false },
        { id: 11, position: 1, title: 'Lección 1', completed: false },
      ],
    });
    expect(store.path()!.lessons.map((item) => item.position)).toEqual([1, 2]);
    expect(store.path()!.nextLesson!.position).toBe(1);

    store.completeLesson(store.lesson()!);
    const request = http.expectOne('/api/v1/lessons/11/completions');
    expect(request.request.method).toBe('POST');
    request.flush({ lessonId: 11, completed: true });

    expect(store.lesson()!.completed).toBe(true);
    expect(store.path()!.percent).toBe(50);
    expect(store.path()!.nextLesson!.position).toBe(2);
    expect(store.paths().find((item) => item.slug === 'ruta-a')!.percent).toBe(50);
    expect(store.paths().find((item) => item.slug === 'ruta-b')!.percent).toBe(0);
    expect(store.topics()[0].completedCount).toBe(1);
    expect(store.topics()[0].percent).toBe(50);
  });

  it('updates the path topic and reflects the course in the selected topic', () => {
    store.loadPath('ruta-a');
    http.expectOne('/api/v1/learning-paths/ruta-a').flush({
      ...path('ruta-a', 1),
      topic: null,
      introHtml: '',
      lessons: [{ id: 11, position: 1, title: 'Lección 1', completed: true }],
    });
    store.loadTopics();
    http.expectOne('/api/v1/knowledge-topics').flush([
      {
        slug: 'mainframe',
        label: 'Mainframe',
        courses: [],
        lessonCount: 0,
        completedCount: 0,
        percent: 0,
      },
    ]);

    store.updatePathTopic(store.path()!, 'mainframe');
    const request = http.expectOne('/api/v1/learning-paths/1/topic');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ topic: 'mainframe' });
    request.flush({ topic: 'mainframe' });

    expect(store.path()!.topic).toBe('mainframe');
    expect(store.topics()[0].courses.map((course) => course.slug)).toEqual(['ruta-a']);
    expect(store.topics()[0].completedCount).toBe(1);
  });

  it('resets cached learning data and loaded flags between users', () => {
    store.loadPaths();
    http.expectOne('/api/v1/learning-paths').flush([path('ruta-a', 1)]);
    store.loadPath('ruta-a');
    http.expectOne('/api/v1/learning-paths/ruta-a').flush({
      ...path('ruta-a', 1),
      introHtml: '',
      lessons: [{ id: 11, position: 1, title: 'Lección 1', completed: true }],
    });
    store.loadLesson('ruta-a', 1);
    http.expectOne('/api/v1/learning-paths/ruta-a/lessons/1').flush(lesson(1, true));
    store.loadLessons();
    http.expectOne('/api/v1/lessons').flush([
      {
        id: 11,
        learningPathSlug: 'ruta-a',
        learningPathTitle: 'Ruta ruta-a',
        position: 1,
        title: 'Lección 1',
        completed: true,
      },
    ]);
    store.loadTopics();
    http.expectOne('/api/v1/knowledge-topics').flush([
      {
        slug: 'mainframe',
        label: 'Mainframe',
        courses: [],
        lessonCount: 0,
        completedCount: 0,
        percent: 0,
      },
    ]);
    expect(store.pathsLoaded()).toBe(true);
    expect(store.lessonsLoaded()).toBe(true);
    expect(store.topicsLoaded()).toBe(true);

    store.loadPaths();
    const pendingPaths = http.expectOne('/api/v1/learning-paths');
    store.reset();
    pendingPaths.flush([path('ruta-a', 2)]);

    expect(store.paths()).toEqual([]);
    expect(store.pathsLoaded()).toBe(false);
    expect(store.path()).toBeNull();
    expect(store.lesson()).toBeNull();
    expect(store.lessons()).toEqual([]);
    expect(store.lessonsLoaded()).toBe(false);
    expect(store.topics()).toEqual([]);
    expect(store.topicsLoaded()).toBe(false);
    expect(store.totalPercent()).toBe(0);
  });

  it('does not send a completed lesson again', () => {
    store.loadLesson('ruta-a', 2);
    http.expectOne('/api/v1/learning-paths/ruta-a/lessons/2').flush(lesson(2, true));
    http.expectOne('/api/v1/learning-paths/ruta-a').flush({ ...path('ruta-a', 2), introHtml: '', lessons: [] });
    store.completeLesson(store.lesson()!);
    http.expectNone('/api/v1/lessons/12/completions');
  });

  it('translates a missing path into a not-found message', () => {
    store.loadPath('no-existe');
    http.expectOne('/api/v1/learning-paths/no-existe').flush({}, { status: 404, statusText: 'Not Found' });
    expect(store.error()).toBe('learning.error.not-found');
  });
});
