import { BaseEntity } from '../../../shared/domain/model/base-entity';

export class AttemptSummary implements BaseEntity {
  #id: number;
  #assessmentId: number;
  #assessmentTitle: string;
  #area: string;
  #score: number;
  #passed: boolean;
  #startedAt: string;

  constructor(attempt: {
    id: number;
    assessmentId: number;
    assessmentTitle: string;
    area: string;
    score: number;
    passed: boolean;
    startedAt: string;
  }) {
    this.#id = attempt.id;
    this.#assessmentId = attempt.assessmentId;
    this.#assessmentTitle = attempt.assessmentTitle;
    this.#area = attempt.area;
    this.#score = attempt.score;
    this.#passed = attempt.passed;
    this.#startedAt = attempt.startedAt;
  }

  get id(): number {
    return this.#id;
  }
  set id(value: number) {
    this.#id = value;
  }

  get assessmentId(): number {
    return this.#assessmentId;
  }
  set assessmentId(value: number) {
    this.#assessmentId = value;
  }

  get assessmentTitle(): string {
    return this.#assessmentTitle;
  }
  set assessmentTitle(value: string) {
    this.#assessmentTitle = value;
  }

  get area(): string {
    return this.#area;
  }
  set area(value: string) {
    this.#area = value;
  }

  get score(): number {
    return this.#score;
  }
  set score(value: number) {
    this.#score = value;
  }

  get passed(): boolean {
    return this.#passed;
  }
  set passed(value: boolean) {
    this.#passed = value;
  }

  get startedAt(): string {
    return this.#startedAt;
  }
  set startedAt(value: string) {
    this.#startedAt = value;
  }
}
