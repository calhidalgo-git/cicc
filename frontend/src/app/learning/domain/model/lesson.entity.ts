import { BaseEntity } from '../../../shared/domain/model/base-entity';

/**
 * A lesson as it is read: its content, where it is in its path and whether it is completed.
 */
export class Lesson implements BaseEntity {
  #id: number;
  #learningPathSlug: string;
  #learningPathTitle: string;
  #position: number;
  #number: number;
  #total: number;
  #title: string;
  #bodyHtml: string;
  #completed: boolean;
  #previousPosition: number | null;
  #nextPosition: number | null;

  constructor(lesson: {
    id: number;
    learningPathSlug: string;
    learningPathTitle: string;
    position: number;
    number: number;
    total: number;
    title: string;
    bodyHtml: string;
    completed: boolean;
    previousPosition: number | null;
    nextPosition: number | null;
  }) {
    this.#id = lesson.id;
    this.#learningPathSlug = lesson.learningPathSlug;
    this.#learningPathTitle = lesson.learningPathTitle;
    this.#position = lesson.position;
    this.#number = lesson.number;
    this.#total = lesson.total;
    this.#title = lesson.title;
    this.#bodyHtml = lesson.bodyHtml;
    this.#completed = lesson.completed;
    this.#previousPosition = lesson.previousPosition;
    this.#nextPosition = lesson.nextPosition;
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

  get number(): number {
    return this.#number;
  }

  set number(value: number) {
    this.#number = value;
  }

  get total(): number {
    return this.#total;
  }

  set total(value: number) {
    this.#total = value;
  }

  get title(): string {
    return this.#title;
  }

  set title(value: string) {
    this.#title = value;
  }

  get bodyHtml(): string {
    return this.#bodyHtml;
  }

  set bodyHtml(value: string) {
    this.#bodyHtml = value;
  }

  get completed(): boolean {
    return this.#completed;
  }

  set completed(value: boolean) {
    this.#completed = value;
  }

  get previousPosition(): number | null {
    return this.#previousPosition;
  }

  set previousPosition(value: number | null) {
    this.#previousPosition = value;
  }

  get nextPosition(): number | null {
    return this.#nextPosition;
  }

  set nextPosition(value: number | null) {
    this.#nextPosition = value;
  }
}
