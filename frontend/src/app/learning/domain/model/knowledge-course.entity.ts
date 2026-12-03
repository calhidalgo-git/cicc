import { BaseEntity } from '../../../shared/domain/model/base-entity';

export class KnowledgeCourse implements BaseEntity {
  #id: number;
  #slug: string;
  #title: string;
  #area: string;
  #lessonCount: number;
  #completedCount: number;
  #percent: number;

  constructor(course: {
    id: number;
    slug: string;
    title: string;
    area: string;
    lessonCount: number;
    completedCount: number;
    percent: number;
  }) {
    this.#id = course.id;
    this.#slug = course.slug;
    this.#title = course.title;
    this.#area = course.area;
    this.#lessonCount = course.lessonCount;
    this.#completedCount = course.completedCount;
    this.#percent = course.percent;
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

  get lessonCount(): number {
    return this.#lessonCount;
  }

  set lessonCount(value: number) {
    this.#lessonCount = value;
  }

  get completedCount(): number {
    return this.#completedCount;
  }

  set completedCount(value: number) {
    this.#completedCount = value;
  }

  get percent(): number {
    return this.#percent;
  }

  set percent(value: number) {
    this.#percent = value;
  }

  withCompletedLesson(): KnowledgeCourse {
    const completedCount = Math.min(this.#lessonCount, this.#completedCount + 1);
    return new KnowledgeCourse({
      id: this.#id,
      slug: this.#slug,
      title: this.#title,
      area: this.#area,
      lessonCount: this.#lessonCount,
      completedCount,
      percent: this.#lessonCount === 0 ? 0 : Math.round((100 * completedCount) / this.#lessonCount),
    });
  }
}
