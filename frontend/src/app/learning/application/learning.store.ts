import { computed, inject, Injectable, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { retry } from 'rxjs';
import { LearningApi } from '../infrastructure/learning-api';
import { LearningPath } from '../domain/model/learning-path.entity';
import { LearningPathDetail } from '../domain/model/learning-path-detail.entity';
import { Lesson } from '../domain/model/lesson.entity';
import { LessonSummary } from '../domain/model/lesson-summary.entity';
import { KnowledgeTopic } from '../domain/model/knowledge-topic.entity';
import { KnowledgeCourse } from '../domain/model/knowledge-course.entity';

export const AREAS = ['Mainframe', 'Distribuido', 'Transversal'] as const;

@Injectable({
  providedIn: 'root',
})
export class LearningStore {
  readonly #learningApi = inject(LearningApi);
  #sessionGeneration = 0;

  readonly #pathsSignal = signal<LearningPath[]>([]);
  readonly paths = this.#pathsSignal.asReadonly();
  readonly #pathsLoadedSignal = signal<boolean>(false);
  readonly pathsLoaded = this.#pathsLoadedSignal.asReadonly();

  readonly #pathSignal = signal<LearningPathDetail | null>(null);
  readonly path = this.#pathSignal.asReadonly();

  readonly #lessonSignal = signal<Lesson | null>(null);
  readonly lesson = this.#lessonSignal.asReadonly();

  readonly #lessonsSignal = signal<LessonSummary[]>([]);
  readonly lessons = this.#lessonsSignal.asReadonly();
  readonly #lessonsLoadedSignal = signal<boolean>(false);
  readonly lessonsLoaded = this.#lessonsLoadedSignal.asReadonly();

  readonly #topicsSignal = signal<KnowledgeTopic[]>([]);
  readonly topics = this.#topicsSignal.asReadonly();
  readonly #topicsLoadedSignal = signal<boolean>(false);
  readonly topicsLoaded = this.#topicsLoadedSignal.asReadonly();
  readonly #topicsErrorSignal = signal<string | null>(null);
  readonly topicsError = this.#topicsErrorSignal.asReadonly();
  readonly #topicUpdatingSignal = signal<boolean>(false);
  readonly topicUpdating = this.#topicUpdatingSignal.asReadonly();
  readonly #topicUpdateErrorSignal = signal<string | null>(null);
  readonly topicUpdateError = this.#topicUpdateErrorSignal.asReadonly();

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

  loadPaths(): void {
    const generation = this.#sessionGeneration;
    this.#errorSignal.set(null);
    this.#learningApi
      .getPaths()
      .pipe(retry(1))
      .subscribe({
        next: (paths) => {
          if (!this.#isCurrentSession(generation)) return;
          this.#pathsSignal.set([...paths].sort((a, b) => a.position - b.position));
          this.#pathsLoadedSignal.set(true);
        },
        error: (err: HttpErrorResponse) => {
          if (this.#isCurrentSession(generation)) {
            this.#errorSignal.set(this.#formatError(err, 'learning.error.load-paths'));
          }
        },
      });
  }

  loadPath(slug: string): void {
    const generation = this.#sessionGeneration;
    if (this.#pathSignal()?.slug !== slug) {
      this.#pathSignal.set(null);
    }
    this.#errorSignal.set(null);
    this.#learningApi.getPath(slug).subscribe({
      next: (path) => {
        if (this.#isCurrentSession(generation)) this.#pathSignal.set(path);
      },
      error: (err: HttpErrorResponse) => {
        if (this.#isCurrentSession(generation)) {
          this.#errorSignal.set(this.#formatError(err, 'learning.error.load-path'));
        }
      },
    });
  }

  loadLesson(slug: string, position: number): void {
    const generation = this.#sessionGeneration;
    this.#lessonSignal.set(null);
    this.#errorSignal.set(null);
    this.#learningApi.getLesson(slug, position).subscribe({
      next: (lesson) => {
        if (this.#isCurrentSession(generation)) this.#lessonSignal.set(lesson);
      },
      error: (err: HttpErrorResponse) => {
        if (this.#isCurrentSession(generation)) {
          this.#errorSignal.set(this.#formatError(err, 'learning.error.load-lesson'));
        }
      },
    });
    if (this.#pathSignal()?.slug !== slug) {
      this.loadPath(slug);
    }
  }

  loadLessons(): void {
    const generation = this.#sessionGeneration;
    this.#errorSignal.set(null);
    this.#learningApi
      .getLessons()
      .pipe(retry(1))
      .subscribe({
        next: (lessons) => {
          if (!this.#isCurrentSession(generation)) return;
          this.#lessonsSignal.set([...lessons].sort((a, b) => a.position - b.position));
          this.#lessonsLoadedSignal.set(true);
        },
        error: (err: HttpErrorResponse) => {
          if (this.#isCurrentSession(generation)) {
            this.#errorSignal.set(this.#formatError(err, 'learning.error.load-lessons'));
          }
        },
      });
  }

  loadTopics(): void {
    if (this.#topicsLoadedSignal()) return;
    const generation = this.#sessionGeneration;
    this.#topicsErrorSignal.set(null);
    this.#learningApi
      .getKnowledgeTopics()
      .pipe(retry(1))
      .subscribe({
        next: (topics) => {
          if (!this.#isCurrentSession(generation)) return;
          this.#topicsSignal.set(topics);
          this.#topicsLoadedSignal.set(true);
        },
        error: (err: HttpErrorResponse) => {
          if (this.#isCurrentSession(generation)) {
            this.#topicsErrorSignal.set(this.#formatError(err, 'learning.error.load-topics'));
          }
        },
      });
  }

  updatePathTopic(path: LearningPathDetail, topic: string | null): void {
    if (this.#topicUpdatingSignal() || path.topic === topic) return;
    const generation = this.#sessionGeneration;
    this.#topicUpdatingSignal.set(true);
    this.#topicUpdateErrorSignal.set(null);
    this.#learningApi.updatePathTopic(path.id, topic).subscribe({
      next: () => {
        if (!this.#isCurrentSession(generation)) return;
        this.#topicUpdatingSignal.set(false);
        if (this.#pathSignal()?.id === path.id) this.#pathSignal.update((current) => current?.withTopic(topic) ?? null);
        this.#pathsSignal.update((paths) =>
          paths.map((item) => (item.id === path.id ? item.withTopic(topic) : item)),
        );
        if (this.#topicsLoadedSignal()) this.#applyPathTopicChange(path, topic);
      },
      error: (err: HttpErrorResponse) => {
        if (!this.#isCurrentSession(generation)) return;
        this.#topicUpdatingSignal.set(false);
        this.#topicUpdateErrorSignal.set(this.#formatError(err, 'learning.error.update-topic'));
      },
    });
  }

  /**
   * Marks the lesson as completed and updates the lesson, its path and the catalog at once,
   * without loading them again. Repeating it changes nothing in the API.
   */
  completeLesson(lesson: Lesson): void {
    if (lesson.completed || this.#completingSignal()) return;
    const generation = this.#sessionGeneration;
    this.#completingSignal.set(true);
    this.#learningApi.completeLesson(lesson.id).subscribe({
      next: () => {
        if (!this.#isCurrentSession(generation)) return;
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
        this.#updateTopicProgress(lesson);
      },
      error: () => {
        if (!this.#isCurrentSession(generation)) return;
        this.#completingSignal.set(false);
        this.#errorSignal.set('learning.error.complete');
      },
    });
  }

  clearError(): void {
    this.#errorSignal.set(null);
  }

  reset(): void {
    this.#sessionGeneration += 1;
    this.#pathsSignal.set([]);
    this.#pathsLoadedSignal.set(false);
    this.#pathSignal.set(null);
    this.#lessonSignal.set(null);
    this.#lessonsSignal.set([]);
    this.#lessonsLoadedSignal.set(false);
    this.#topicsSignal.set([]);
    this.#topicsLoadedSignal.set(false);
    this.#topicsErrorSignal.set(null);
    this.#topicUpdatingSignal.set(false);
    this.#topicUpdateErrorSignal.set(null);
    this.#completingSignal.set(false);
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

  #applyPathTopicChange(path: LearningPathDetail, topicSlug: string | null): void {
    const course = new KnowledgeCourse({
      id: path.id,
      slug: path.slug,
      title: path.title,
      area: path.area,
      lessonCount: path.lessons.length,
      completedCount: path.completedCount,
      percent: path.percent,
    });
    this.#topicsSignal.update((topics) =>
      topics.map((topic) => {
        let courses = topic.courses.filter((item) => item.id !== path.id);
        if (topic.slug === topicSlug) courses = [...courses, course];
        return this.#topicWithCourses(topic, courses);
      }),
    );
  }

  #updateTopicProgress(lesson: Lesson): void {
    if (!this.#topicsLoadedSignal()) return;
    this.#topicsSignal.update((topics) =>
      topics.map((topic) => {
        const index = topic.courses.findIndex((course) => course.slug === lesson.learningPathSlug);
        if (index === -1) return topic;
        const courses = [...topic.courses];
        courses[index] = courses[index].withCompletedLesson();
        return this.#topicWithCourses(topic, courses);
      }),
    );
  }

  #topicWithCourses(topic: KnowledgeTopic, courses: KnowledgeCourse[]): KnowledgeTopic {
    const lessonCount = courses.reduce((total, course) => total + course.lessonCount, 0);
    const completedCount = courses.reduce((total, course) => total + course.completedCount, 0);
    return new KnowledgeTopic({
      id: topic.id,
      slug: topic.slug,
      label: topic.label,
      courses,
      lessonCount,
      completedCount,
      percent: lessonCount === 0 ? 0 : Math.round((100 * completedCount) / lessonCount),
    });
  }

  #isCurrentSession(generation: number): boolean {
    return generation === this.#sessionGeneration;
  }

  #formatError(error: HttpErrorResponse, fallback: string): string {
    if (error.status === 403) return 'learning.error.forbidden';
    if (error.status === 404) return 'learning.error.not-found';
    return fallback;
  }
}
