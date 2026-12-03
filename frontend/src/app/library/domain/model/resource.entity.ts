import { BaseEntity } from '../../../shared/domain/model/base-entity';
import { ResourceVersion } from './resource-version.entity';

export class Resource implements BaseEntity {
  #id: number;
  #title: string;
  #displayTitle: string;
  #area: string;
  #kind: string;
  #displayKind: string;
  #description: string;
  #url: string | null;
  #published: boolean;
  #learningPathId: number | null;
  #learningPathSlug: string | null;
  #versionCount: number;
  #versions: ResourceVersion[];

  constructor(resource: {
    id: number;
    title: string;
    displayTitle: string;
    area: string;
    kind: string;
    displayKind: string;
    description: string;
    url: string | null;
    published: boolean;
    learningPathId: number | null;
    learningPathSlug: string | null;
    versionCount: number;
    versions?: ResourceVersion[];
  }) {
    this.#id = resource.id;
    this.#title = resource.title;
    this.#displayTitle = resource.displayTitle;
    this.#area = resource.area;
    this.#kind = resource.kind;
    this.#displayKind = resource.displayKind;
    this.#description = resource.description;
    this.#url = resource.url;
    this.#published = resource.published;
    this.#learningPathId = resource.learningPathId;
    this.#learningPathSlug = resource.learningPathSlug;
    this.#versionCount = resource.versionCount;
    this.#versions = resource.versions ?? [];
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

  get displayTitle(): string {
    return this.#displayTitle;
  }

  set displayTitle(value: string) {
    this.#displayTitle = value;
  }

  get area(): string {
    return this.#area;
  }

  set area(value: string) {
    this.#area = value;
  }

  get kind(): string {
    return this.#kind;
  }

  set kind(value: string) {
    this.#kind = value;
  }

  get displayKind(): string {
    return this.#displayKind;
  }

  set displayKind(value: string) {
    this.#displayKind = value;
  }

  get description(): string {
    return this.#description;
  }

  set description(value: string) {
    this.#description = value;
  }

  get url(): string | null {
    return this.#url;
  }

  set url(value: string | null) {
    this.#url = value;
  }

  get published(): boolean {
    return this.#published;
  }

  set published(value: boolean) {
    this.#published = value;
  }

  get learningPathId(): number | null {
    return this.#learningPathId;
  }

  set learningPathId(value: number | null) {
    this.#learningPathId = value;
  }

  get learningPathSlug(): string | null {
    return this.#learningPathSlug;
  }

  set learningPathSlug(value: string | null) {
    this.#learningPathSlug = value;
  }

  get versionCount(): number {
    return this.#versionCount;
  }

  set versionCount(value: number) {
    this.#versionCount = value;
  }

  get versions(): ResourceVersion[] {
    return this.#versions;
  }

  set versions(value: ResourceVersion[]) {
    this.#versions = value;
  }
}
