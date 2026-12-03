import { BaseEntity } from '../../../shared/domain/model/base-entity';

/**
 * A learning path of the catalog, with the progress of the signed-in user.
 */
export class LearningPath implements BaseEntity {
  #id: number;
  #slug: string;
  #title: string;
  #area: string;
  #description: string;
  #position: number;
  #official: boolean;
  #topic: string | null;
  #lessonCount: number;
  #completedCount: number;
  #percent: number;

  constructor(path: {
    id: number;
    slug: string;
    title: string;
    area: string;
    description: string;
    position: number;
    official: boolean;
    topic: string | null;
    lessonCount: number;
    completedCount: number;
    percent: number;
  }) {
    this.#id = path.id;
    this.#slug = path.slug;
    this.#title = path.title;
    this.#area = path.area;
    this.#description = path.description;
    this.#position = path.position;
    this.#official = path.official;
    this.#topic = path.topic;
    this.#lessonCount = path.lessonCount;
    this.#completedCount = path.completedCount;
    this.#percent = path.percent;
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

  get position(): number {
    return this.#position;
  }

  set position(value: number) {
    this.#position = value;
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

  withTopic(topic: string | null): LearningPath {
    return new LearningPath({
      id: this.#id,
      slug: this.#slug,
      title: this.#title,
      area: this.#area,
      description: this.#description,
      position: this.#position,
      official: this.#official,
      topic,
      lessonCount: this.#lessonCount,
      completedCount: this.#completedCount,
      percent: this.#percent,
    });
  }
}
