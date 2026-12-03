import { BaseEntity } from '../../../shared/domain/model/base-entity';

export interface LessonSummary {
  id: number;
  position: number;
  title: string;
  completed: boolean;
}

/**
 * The cover of a learning path: introduction, lessons and progress of the signed-in user.
 */
export class LearningPathDetail implements BaseEntity {
  #id: number;
  #slug: string;
  #title: string;
  #area: string;
  #description: string;
  #introHtml: string;
  #official: boolean;
  #topic: string | null;
  #lessons: LessonSummary[];

  constructor(path: {
    id: number;
    slug: string;
    title: string;
    area: string;
    description: string;
    introHtml: string;
    official: boolean;
    topic: string | null;
    lessons: LessonSummary[];
  }) {
    this.#id = path.id;
    this.#slug = path.slug;
    this.#title = path.title;
    this.#area = path.area;
    this.#description = path.description;
    this.#introHtml = path.introHtml;
    this.#official = path.official;
    this.#topic = path.topic;
    this.#lessons = path.lessons;
  }

  get id(): number {
    return this.#id;
  }

  set id(value: number) {
    this.#id = value;
  }

  get slug(): string {
    return this.#slug;
  }

  set slug(value: string) {
    this.#slug = value;
  }

  get title(): string {
    return this.#title;
  }

  set title(value: string) {
    this.#title = value;
  }

  get area(): string {
    return this.#area;
  }

  set area(value: string) {
    this.#area = value;
  }

  get description(): string {
    return this.#description;
  }

  set description(value: string) {
    this.#description = value;
  }

  get introHtml(): string {
    return this.#introHtml;
  }

  set introHtml(value: string) {
    this.#introHtml = value;
  }

  get official(): boolean {
    return this.#official;
  }

  set official(value: boolean) {
    this.#official = value;
  }

  get topic(): string | null {
    return this.#topic;
  }

  set topic(value: string | null) {
    this.#topic = value;
  }

  get lessons(): LessonSummary[] {
    return this.#lessons;
  }

  set lessons(value: LessonSummary[]) {
    this.#lessons = value;
  }

  get completedCount(): number {
    return this.#lessons.filter((lesson) => lesson.completed).length;
  }

  get percent(): number {
    return this.#lessons.length === 0 ? 0 : Math.round((100 * this.completedCount) / this.#lessons.length);
  }

  /** The first lesson not completed yet, or the first one when all are done. */
  get nextLesson(): LessonSummary | null {
    return this.#lessons.find((lesson) => !lesson.completed) ?? this.#lessons[0] ?? null;
  }

  /** A copy with one lesson marked as completed. */
  withCompleted(lessonId: number): LearningPathDetail {
    return new LearningPathDetail({
      id: this.#id,
      slug: this.#slug,
      title: this.#title,
      area: this.#area,
      description: this.#description,
      introHtml: this.#introHtml,
      official: this.#official,
      topic: this.#topic,
      lessons: this.#lessons.map((lesson) => (lesson.id === lessonId ? { ...lesson, completed: true } : lesson)),
    });
  }

  withTopic(topic: string | null): LearningPathDetail {
    return new LearningPathDetail({
      id: this.#id,
      slug: this.#slug,
      title: this.#title,
      area: this.#area,
      description: this.#description,
      introHtml: this.#introHtml,
      official: this.#official,
      topic,
      lessons: this.#lessons,
    });
  }
}
