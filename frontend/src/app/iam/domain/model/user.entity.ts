import { BaseEntity } from '../../../shared/domain/model/base-entity';

export class User implements BaseEntity {
  #id: number;
  #username: string;
  #fullName: string;
  #roles: string[];
  #permissions: string[];

  constructor(user: {
    id: number;
    username: string;
    fullName: string;
    roles: string[];
    permissions: string[];
  }) {
    this.#id = user.id;
    this.#username = user.username;
    this.#fullName = user.fullName;
    this.#roles = user.roles;
    this.#permissions = user.permissions;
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

  get displayName(): string {
    return this.#fullName || this.#username;
  }

  get firstName(): string {
    return this.displayName.split(' ')[0];
  }

  get initials(): string {
    return this.displayName
      .split(' ')
      .filter((part) => part.length > 0)
      .slice(0, 2)
      .map((part) => part[0].toUpperCase())
      .join('');
  }

  hasPermission(permission: string): boolean {
    return this.#permissions.includes(permission);
  }
}
