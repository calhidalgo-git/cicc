import { BaseEntity } from '../../../shared/domain/model/base-entity';

export class ResourceVersion implements BaseEntity {
  #id: number;
  #number: number;
  #notes: string | null;
  #hasFile: boolean;
  #fileName: string | null;
  #createdAt: string;

  constructor(version: {
    id: number;
    number: number;
    notes: string | null;
    hasFile: boolean;
    fileName: string | null;
    createdAt: string;
  }) {
    this.#id = version.id;
    this.#number = version.number;
    this.#notes = version.notes;
    this.#hasFile = version.hasFile;
    this.#fileName = version.fileName;
    this.#createdAt = version.createdAt;
  }

  get id(): number {
    return this.#id;
  }

  set id(value: number) {
    this.#id = value;
  }

  get number(): number {
    return this.#number;
  }

  set number(value: number) {
    this.#number = value;
  }

  get notes(): string | null {
    return this.#notes;
  }

  set notes(value: string | null) {
    this.#notes = value;
  }

  get hasFile(): boolean {
    return this.#hasFile;
  }

  set hasFile(value: boolean) {
    this.#hasFile = value;
  }

  get fileName(): string | null {
    return this.#fileName;
  }

  set fileName(value: string | null) {
    this.#fileName = value;
  }

  get createdAt(): string {
    return this.#createdAt;
  }

  set createdAt(value: string) {
    this.#createdAt = value;
  }
}
