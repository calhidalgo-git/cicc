import { BaseEntity } from '../../../shared/domain/model/base-entity';

export class Section implements BaseEntity {
  #id: number;
  #slug: string;
  #label: string;
  #icon: string;

  constructor(section: { id: number; slug: string; label: string; icon: string }) {
    this.#id = section.id;
    this.#slug = section.slug;
    this.#label = section.label;
    this.#icon = section.icon;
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

  get icon(): string {
    return this.#icon;
  }

  set icon(value: string) {
    this.#icon = value;
  }
}
