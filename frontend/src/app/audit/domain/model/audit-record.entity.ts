import { BaseEntity } from '../../../shared/domain/model/base-entity';

/** Something that happened in the platform, with who did it and when. */
export class AuditRecord implements BaseEntity {
  #id: number;
  #username: string;
  #action: string;
  #createdAt: string;

  constructor(record: { id: number; username: string; action: string; createdAt: string }) {
    this.#id = record.id;
    this.#username = record.username;
    this.#action = record.action;
    this.#createdAt = record.createdAt;
  }

  get id(): number {
    return this.#id;
  }

  set id(value: number) {
    this.#id = value;
  }

  /** Empty when the account no longer exists, or for failed sign-ins. */
  get username(): string {
    return this.#username;
  }

  set username(value: string) {
    this.#username = value;
  }

  get action(): string {
    return this.#action;
  }

  set action(value: string) {
    this.#action = value;
  }

  get createdAt(): string {
    return this.#createdAt;
  }

  set createdAt(value: string) {
    this.#createdAt = value;
  }
}
