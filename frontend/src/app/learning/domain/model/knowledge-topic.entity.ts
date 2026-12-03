import { BaseEntity } from '../../../shared/domain/model/base-entity';
import { KnowledgeCourse } from './knowledge-course.entity';

export class KnowledgeTopic implements BaseEntity {
  #id: number;
  #slug: string;
  #label: string;
  #courses: KnowledgeCourse[];
  #lessonCount: number;
  #completedCount: number;
  #percent: number;

  constructor(topic: {
    id: number;
    slug: string;
    label: string;
    courses: KnowledgeCourse[];
    lessonCount: number;
    completedCount: number;
    percent: number;
  }) {
    this.#id = topic.id;
    this.#slug = topic.slug;
    this.#label = topic.label;
    this.#courses = topic.courses;
    this.#lessonCount = topic.lessonCount;
    this.#completedCount = topic.completedCount;
    this.#percent = topic.percent;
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

  get label(): string {
    return this.#label;
  }

  set label(value: string) {
    this.#label = value;
  }

  get courses(): KnowledgeCourse[] {
    return this.#courses;
  }

  set courses(value: KnowledgeCourse[]) {
    this.#courses = value;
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
}
