import { computed, inject, Injectable, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { retry } from 'rxjs';
import { LearningApi } from '../infrastructure/learning-api';
import { LearningPath } from '../domain/model/learning-path.entity';
import { LearningPathDetail } from '../domain/model/learning-path-detail.entity';
import { Lesson } from '../domain/model/lesson.entity';
import { LessonSummary } from '../domain/model/lesson-summary.entity';

export const AREAS = ['Mainframe', 'Distribuido', 'Transversal'] as const;

@Injectable({
  providedIn: 'root',
})
export class LearningStore {
  readonly #learningApi = inject(LearningApi);

  readonly #pathsSignal = signal<LearningPath[]>([]);
  readonly paths = this.#pathsSignal.asReadonly();
  readonly #pathsLoadedSignal = signal<boolean>(false);
  readonly pathsLoaded = this.#pathsLoadedSignal.asReadonly();

  readonly #pathSignal = signal<LearningPathDetail | null>(null);
  readonly path = this.#pathSignal.asReadonly();

  readonly #lessonSignal = signal<Lesson | null>(null);
  readonly lesson = this.#lessonSignal.asReadonly();

  readonly #myLessonsSignal = signal<LessonSummary[]>([]);
  readonly myLessons = this.#myLessonsSignal.asReadonly();
  readonly #myLessonsLoadedSignal = signal<boolean>(false);
  readonly myLessonsLoaded = this.#myLessonsLoadedSignal.asReadonly();

  readonly #completingSignal = signal<boolean>(false);
  readonly completing = this.#completingSignal.asReadonly();

  readonly #errorSignal = signal<string | null>(null);
  readonly error = this.#errorSignal.asReadonly();

  /** Total progress over every path of the catalog. */
  readonly totalPercent = computed(() => {
    const lessons = this.paths().reduce((sum, path) => sum + path.lessonCount, 0);
    const done = this.paths().reduce((sum, path) => sum + path.completedCount, 0);
    return lessons === 0 ? 0 : Math.round((100 * done) / lessons);
  });

  loadMyLessons(): void {
    this.#errorSignal.set(null);
    this.#myLessonsLoadedSignal.set(false);
    this.#learningApi.getLessons().subscribe({
      next: (lessons) => {
        this.#myLessonsSignal.set(lessons);
        this.#myLessonsLoadedSignal.set(true);
      },
      error: (err: HttpErrorResponse) => {
        this.#myLessonsLoadedSignal.set(true);
        this.#errorSignal.set(this.#formatError(err, 'learning.error.load-lessons'));
      },
    });
  }

  loadPaths(): void {
    this.#errorSignal.set(null);
    this.#learningApi
      .getPaths()
      .pipe(retry(1))
      .subscribe({
        next: (paths) => {
          this.#pathsSignal.set([...paths].sort((a, b) => a.position - b.position));
          this.#pathsLoadedSignal.set(true);
        },
        error: (err: HttpErrorResponse) => this.#errorSignal.set(this.#formatError(err, 'learning.error.load-paths')),
      });
  }

  loadPath(slug: string): void {
    if (this.#pathSignal()?.slug !== slug) {
      this.#pathSignal.set(null);
    }
    this.#errorSignal.set(null);
    this.#learningApi.getPath(slug).subscribe({
      next: (path) => this.#pathSignal.set(path),
      error: (err: HttpErrorResponse) => this.#errorSignal.set(this.#formatError(err, 'learning.error.load-path')),
    });
  }

  loadLesson(slug: string, position: number): void {
    this.#lessonSignal.set(null);
    this.#errorSignal.set(null);
    this.#learningApi.getLesson(slug, position).subscribe({
      next: (lesson) => this.#lessonSignal.set(lesson),
      error: (err: HttpErrorResponse) => this.#errorSignal.set(this.#formatError(err, 'learning.error.load-lesson')),
    });
    if (this.#pathSignal()?.slug !== slug) {
      this.loadPath(slug);
    }
  }

  /**
   * Marks the lesson as completed and updates the lesson, its path and the catalog at once,
   * without loading them again. Repeating it changes nothing in the API.
   */
  completeLesson(lesson: Lesson): void {
    if (lesson.completed || this.#completingSignal()) return;
    this.#completingSignal.set(true);
    this.#learningApi.completeLesson(lesson.id).subscribe({
      next: () => {
        this.#completingSignal.set(false);
        const current = this.#lessonSignal();
        if (current?.id === lesson.id) {
          this.#lessonSignal.set(new Lesson({ ...this.#lessonState(current), completed: true }));
        }
        const path = this.#pathSignal();
        const wasCompleted = path?.lessons.find((item) => item.id === lesson.id)?.completed ?? false;
        if (path && path.slug === lesson.learningPathSlug) {
          this.#pathSignal.set(path.withCompleted(lesson.id));
        }
        if (!wasCompleted) {
          this.#pathsSignal.update((paths) =>
            paths.map((item) => {
              if (item.slug !== lesson.learningPathSlug) return item;
              const completedCount = Math.min(item.lessonCount, item.completedCount + 1);
              return new LearningPath({
                id: item.id,
                slug: item.slug,
                title: item.title,
                area: item.area,
                description: item.description,
                position: item.position,
                official: item.official,
                topic: item.topic,
                lessonCount: item.lessonCount,
                completedCount,
                percent: item.lessonCount === 0 ? 0 : Math.round((100 * completedCount) / item.lessonCount),
              });
            }),
          );
        }
      },
      error: () => {
        this.#completingSignal.set(false);
        this.#errorSignal.set('learning.error.complete');
      },
    });
  }

  clearError(): void {
    this.#errorSignal.set(null);
  }

  #lessonState(lesson: Lesson) {
    return {
      id: lesson.id,
      learningPathSlug: lesson.learningPathSlug,
      learningPathTitle: lesson.learningPathTitle,
      position: lesson.position,
      number: lesson.number,
      total: lesson.total,
      title: lesson.title,
      bodyHtml: lesson.bodyHtml,
      completed: lesson.completed,
      previousPosition: lesson.previousPosition,
      nextPosition: lesson.nextPosition,
    };
  }

  #formatError(error: HttpErrorResponse, fallback: string): string {
    if (error.status === 403) return 'learning.error.forbidden';
    if (error.status === 404) return 'learning.error.not-found';
    return fallback;
  }
}
