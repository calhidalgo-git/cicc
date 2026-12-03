import { BaseEntity } from '../../../shared/domain/model/base-entity';

/** A role with the permission codes it grants. */
export class Role implements BaseEntity {
  #id: number;
  #name: string;
  #permissions: string[];

  constructor(value: { id: number; name: string; permissions: string[] }) {
    this.#id = value.id;
    this.#name = value.name;
    this.#permissions = value.permissions;
  }

  get id(): number {
    return this.#id;
  }

  set id(value: number) {
    this.#id = value;
  }

  get name(): string {
    return this.#name;
  }

  set name(value: string) {
    this.#name = value;
  }

  get permissions(): string[] {
    return this.#permissions;
  }

  set permissions(value: string[]) {
    this.#permissions = value;
  }
}
