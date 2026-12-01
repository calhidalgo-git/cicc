import { BaseEntity } from '../../../shared/domain/model/base-entity';

export interface SectionBlock {
  title: string;
  bodyHtml: string;
}

export class SectionPage implements BaseEntity {
  #id: number;
  #slug: string;
  #title: string;
  #introHtml: string;
  #blocks: SectionBlock[];
  #empty: boolean;

  constructor(page: {
    id: number;
    slug: string;
    title: string;
    introHtml: string;
    blocks: SectionBlock[];
    empty: boolean;
  }) {
    this.#id = page.id;
    this.#slug = page.slug;
    this.#title = page.title;
    this.#introHtml = page.introHtml;
    this.#blocks = page.blocks;
    this.#empty = page.empty;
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

  get introHtml(): string {
    return this.#introHtml;
  }

  set introHtml(value: string) {
    this.#introHtml = value;
  }

  get blocks(): SectionBlock[] {
    return this.#blocks;
  }

  set blocks(value: SectionBlock[]) {
    this.#blocks = value;
  }

  get empty(): boolean {
    return this.#empty;
  }

  set empty(value: boolean) {
    this.#empty = value;
  }
}
