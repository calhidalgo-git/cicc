import { BaseEntity } from '../../../shared/domain/model/base-entity';

export interface ExamQuestion {
  id: number;
  text: string;
  options: string[];
}

export interface AttemptResult {
  questionId: number;
  text: string;
  options: string[];
  chosen: number | null;
  correct: number;
  correctOption: string;
  explanation: string;
  right: boolean;
}

export class Attempt implements BaseEntity {
  #id: number;
  #assessmentId: number;
  #assessmentTitle: string;
  #startedAt: string;
  #deadline: string;
  #finished: boolean;
  #score: number | null;
  #passed: boolean | null;
  #questions: ExamQuestion[];
  #answers: Record<string, number>;
  #results: AttemptResult[];

  constructor(attempt: {
    id: number;
    assessmentId: number;
    assessmentTitle: string;
    startedAt: string;
    deadline: string;
    finished: boolean;
    score: number | null;
    passed: boolean | null;
    questions: ExamQuestion[];
    answers: Record<string, number>;
    results: AttemptResult[];
  }) {
    this.#id = attempt.id;
    this.#assessmentId = attempt.assessmentId;
    this.#assessmentTitle = attempt.assessmentTitle;
    this.#startedAt = attempt.startedAt;
    this.#deadline = attempt.deadline;
    this.#finished = attempt.finished;
    this.#score = attempt.score;
    this.#passed = attempt.passed;
    this.#questions = attempt.questions;
    this.#answers = attempt.answers;
    this.#results = attempt.results;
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

  get startedAt(): string {
    return this.#startedAt;
  }
  set startedAt(value: string) {
    this.#startedAt = value;
  }

  get deadline(): string {
    return this.#deadline;
  }
  set deadline(value: string) {
    this.#deadline = value;
  }

  get finished(): boolean {
    return this.#finished;
  }
  set finished(value: boolean) {
    this.#finished = value;
  }

  get score(): number | null {
    return this.#score;
  }
  set score(value: number | null) {
    this.#score = value;
  }

  get passed(): boolean | null {
    return this.#passed;
  }
  set passed(value: boolean | null) {
    this.#passed = value;
  }

  get questions(): ExamQuestion[] {
    return this.#questions;
  }
  set questions(value: ExamQuestion[]) {
    this.#questions = value;
  }

  get answers(): Record<string, number> {
    return this.#answers;
  }
  set answers(value: Record<string, number>) {
    this.#answers = value;
  }

  get results(): AttemptResult[] {
    return this.#results;
  }
  set results(value: AttemptResult[]) {
    this.#results = value;
  }

  withAnswers(answers: Record<string, number>): Attempt {
    return new Attempt({
      id: this.#id,
      assessmentId: this.#assessmentId,
      assessmentTitle: this.#assessmentTitle,
      startedAt: this.#startedAt,
      deadline: this.#deadline,
      finished: this.#finished,
      score: this.#score,
      passed: this.#passed,
      questions: this.#questions,
      answers,
      results: this.#results,
    });
  }
}
