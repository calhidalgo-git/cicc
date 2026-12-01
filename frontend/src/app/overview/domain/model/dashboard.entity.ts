import { BaseEntity } from '../../../shared/domain/model/base-entity';

export interface RecommendedAssessment {
  id: number;
  title: string;
  area: string;
  questionCount: number;
}

export interface PathCard {
  id: number;
  slug: string;
  title: string;
  area: string;
  description: string;
  lessonCount: number;
}

export interface ResourceCard {
  id: number;
  displayTitle: string;
  area: string;
  displayKind: string;
  learningPathSlug: string | null;
}

export class Dashboard implements BaseEntity {
  #id: number;
  #resourceCount: number;
  #progressCount: number;
  #assessmentCount: number;
  #lessonCount: number;
  #areaNames: string[];
  #recommended: RecommendedAssessment | null;
  #paths: PathCard[];
  #resources: ResourceCard[];

  constructor(dashboard: {
    id: number;
    resourceCount: number;
    progressCount: number;
    assessmentCount: number;
    lessonCount: number;
    areaNames: string[];
    recommended?: RecommendedAssessment | null;
    paths: PathCard[];
    resources: ResourceCard[];
  }) {
    this.#id = dashboard.id;
    this.#resourceCount = dashboard.resourceCount;
    this.#progressCount = dashboard.progressCount;
    this.#assessmentCount = dashboard.assessmentCount;
    this.#lessonCount = dashboard.lessonCount;
    this.#areaNames = dashboard.areaNames;
    this.#recommended = dashboard.recommended ?? null;
    this.#paths = dashboard.paths;
    this.#resources = dashboard.resources;
  }

  get id(): number {
    return this.#id;
  }

  set id(value: number) {
    this.#id = value;
  }

  get resourceCount(): number {
    return this.#resourceCount;
  }

  set resourceCount(value: number) {
    this.#resourceCount = value;
  }

  get progressCount(): number {
    return this.#progressCount;
  }

  set progressCount(value: number) {
    this.#progressCount = value;
  }

  get assessmentCount(): number {
    return this.#assessmentCount;
  }

  set assessmentCount(value: number) {
    this.#assessmentCount = value;
  }

  get lessonCount(): number {
    return this.#lessonCount;
  }

  set lessonCount(value: number) {
    this.#lessonCount = value;
  }

  get areaNames(): string[] {
    return this.#areaNames;
  }

  set areaNames(value: string[]) {
    this.#areaNames = value;
  }

  get recommended(): RecommendedAssessment | null {
    return this.#recommended;
  }

  set recommended(value: RecommendedAssessment | null) {
    this.#recommended = value;
  }

  get paths(): PathCard[] {
    return this.#paths;
  }

  set paths(value: PathCard[]) {
    this.#paths = value;
  }

  get resources(): ResourceCard[] {
    return this.#resources;
  }

  set resources(value: ResourceCard[]) {
    this.#resources = value;
  }

  get progressPercent(): number {
    return this.#lessonCount === 0 ? 0 : Math.round((100 * this.#progressCount) / this.#lessonCount);
  }
}
