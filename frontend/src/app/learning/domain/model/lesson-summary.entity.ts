import { BaseEntity } from '../../../shared/domain/model/base-entity';

export class LessonSummary implements BaseEntity {
  #id: number;
  #learningPathSlug: string;
  #learningPathTitle: string;
  #position: number;
  #title: string;
  #completed: boolean;

  constructor(lesson: {
    id: number;
    learningPathSlug: string;
    learningPathTitle: string;
    position: number;
    title: string;
    completed: boolean;
  }) {
    this.#id = lesson.id;
    this.#learningPathSlug = lesson.learningPathSlug;
    this.#learningPathTitle = lesson.learningPathTitle;
    this.#position = lesson.position;
    this.#title = lesson.title;
    this.#completed = lesson.completed;
  }

  get id(): number {
    return this.#id;
  }

  set id(value: number) {
    this.#id = value;
  }

  get learningPathSlug(): string {
    return this.#learningPathSlug;
  }

  set learningPathSlug(value: string) {
    this.#learningPathSlug = value;
  }

  get learningPathTitle(): string {
    return this.#learningPathTitle;
  }

  set learningPathTitle(value: string) {
    this.#learningPathTitle = value;
  }

  get position(): number {
    return this.#position;
  }

  set position(value: number) {
    this.#position = value;
  }

  get title(): string {
    return this.#title;
  }

  set title(value: string) {
    this.#title = value;
  }

  get completed(): boolean {
    return this.#completed;
  }

  set completed(value: boolean) {
    this.#completed = value;
  }
}
