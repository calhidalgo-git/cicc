import { BaseEntity } from '../../../shared/domain/model/base-entity';

/** A question of the bank, with its correct option and explanation (evaluator only). */
export class Question implements BaseEntity {
  #id: number;
  #assessmentId: number;
  #assessmentTitle: string;
  #text: string;
  #options: string[];
  #correct: number;
  #explanation: string;

  constructor(question: {
    id: number;
    assessmentId: number;
    assessmentTitle: string;
    text: string;
    options: string[];
    correct: number;
    explanation: string;
  }) {
    this.#id = question.id;
    this.#assessmentId = question.assessmentId;
    this.#assessmentTitle = question.assessmentTitle;
    this.#text = question.text;
    this.#options = question.options;
    this.#correct = question.correct;
    this.#explanation = question.explanation;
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

  get text(): string {
    return this.#text;
  }

  set text(value: string) {
    this.#text = value;
  }

  get options(): string[] {
    return this.#options;
  }

  set options(value: string[]) {
    this.#options = value;
  }

  get correct(): number {
    return this.#correct;
  }

  set correct(value: number) {
    this.#correct = value;
  }

  get explanation(): string {
    return this.#explanation;
  }

  set explanation(value: string) {
    this.#explanation = value;
  }

  /** The text of the correct option, or an empty string if the index is out of range. */
  get correctOption(): string {
    return this.#options[this.#correct] ?? '';
  }
}
