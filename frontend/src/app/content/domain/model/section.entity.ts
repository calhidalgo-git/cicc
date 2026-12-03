import { BaseEntity } from '../../../shared/domain/model/base-entity';

export class Section implements BaseEntity {
  #id: number;
  #slug: string;
  #label: string;
  #icon: string;
  #group: string;
  #parent: string | null;

  constructor(section: {
    id: number;
    slug: string;
    label: string;
    icon: string;
    group?: string;
    parent?: string | null;
  }) {
    this.#id = section.id;
    this.#slug = section.slug;
    this.#label = section.label;
    this.#icon = section.icon;
    this.#group = section.group ?? 'learn';
    this.#parent = section.parent ?? null;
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

  get group(): string {
    return this.#group;
  }

  set group(value: string) {
    this.#group = value;
  }

  get parent(): string | null {
    return this.#parent;
  }

  set parent(value: string | null) {
    this.#parent = value;
  }
}
