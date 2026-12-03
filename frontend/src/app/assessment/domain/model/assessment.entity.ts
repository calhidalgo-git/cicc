import { BaseEntity } from '../../../shared/domain/model/base-entity';

export class Assessment implements BaseEntity {
  #id: number;
  #title: string;
  #area: string;
  #minutes: number;
  #passScore: number;
  #maxAttempts: number;
  #questionCount: number;
  #attemptsUsed: number;
  #attemptsLeft: number | null;
  #openAttemptId: number | null;
  #passed: boolean;
  #canStart: boolean;

  constructor(assessment: {
    id: number;
    title: string;
    area: string;
    minutes: number;
    passScore: number;
    maxAttempts: number;
    questionCount: number;
    attemptsUsed: number;
    attemptsLeft: number | null;
    openAttemptId: number | null;
    passed: boolean;
    canStart: boolean;
  }) {
    this.#id = assessment.id;
    this.#title = assessment.title;
    this.#area = assessment.area;
    this.#minutes = assessment.minutes;
    this.#passScore = assessment.passScore;
    this.#maxAttempts = assessment.maxAttempts;
    this.#questionCount = assessment.questionCount;
    this.#attemptsUsed = assessment.attemptsUsed;
    this.#attemptsLeft = assessment.attemptsLeft;
    this.#openAttemptId = assessment.openAttemptId;
    this.#passed = assessment.passed;
    this.#canStart = assessment.canStart;
  }

  get id(): number {
    return this.#id;
  }
  set id(value: number) {
    this.#id = value;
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

  get minutes(): number {
    return this.#minutes;
  }
  set minutes(value: number) {
    this.#minutes = value;
  }

  get passScore(): number {
    return this.#passScore;
  }
  set passScore(value: number) {
    this.#passScore = value;
  }

  get maxAttempts(): number {
    return this.#maxAttempts;
  }
  set maxAttempts(value: number) {
    this.#maxAttempts = value;
  }

  get questionCount(): number {
    return this.#questionCount;
  }
  set questionCount(value: number) {
    this.#questionCount = value;
  }

  get attemptsUsed(): number {
    return this.#attemptsUsed;
  }
  set attemptsUsed(value: number) {
    this.#attemptsUsed = value;
  }

  get attemptsLeft(): number | null {
    return this.#attemptsLeft;
  }
  set attemptsLeft(value: number | null) {
    this.#attemptsLeft = value;
  }

  get openAttemptId(): number | null {
    return this.#openAttemptId;
  }
  set openAttemptId(value: number | null) {
    this.#openAttemptId = value;
  }

  get passed(): boolean {
    return this.#passed;
  }
  set passed(value: boolean) {
    this.#passed = value;
  }

  get canStart(): boolean {
    return this.#canStart;
  }
  set canStart(value: boolean) {
    this.#canStart = value;
  }
}
