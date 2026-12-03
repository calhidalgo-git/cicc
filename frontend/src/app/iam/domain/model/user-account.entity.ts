import { BaseEntity } from '../../../shared/domain/model/base-entity';

/** An account as the administrator sees it, active or not. */
export class UserAccount implements BaseEntity {
  #id: number;
  #username: string;
  #fullName: string;
  #active: boolean;
  #roles: string[];
  #permissions: string[];

  constructor(value: { id: number; username: string; fullName: string; active: boolean; roles: string[]; permissions: string[] }) {
    this.#id = value.id;
    this.#username = value.username;
    this.#fullName = value.fullName;
    this.#active = value.active;
    this.#roles = value.roles;
    this.#permissions = value.permissions;
  }

  get id(): number {
    return this.#id;
  }

  set id(value: number) {
    this.#id = value;
  }

  get username(): string {
    return this.#username;
  }

  set username(value: string) {
    this.#username = value;
  }

  get fullName(): string {
    return this.#fullName;
  }

  set fullName(value: string) {
    this.#fullName = value;
  }

  get active(): boolean {
    return this.#active;
  }

  set active(value: boolean) {
    this.#active = value;
  }

  get roles(): string[] {
    return this.#roles;
  }

  set roles(value: string[]) {
    this.#roles = value;
  }

  get permissions(): string[] {
    return this.#permissions;
  }

  set permissions(value: string[]) {
    this.#permissions = value;
  }

  withActive(active: boolean): UserAccount {
    return new UserAccount({
      id: this.#id,
      username: this.#username,
      fullName: this.#fullName,
      active,
      roles: this.#roles,
      permissions: this.#permissions,
    });
  }
}
