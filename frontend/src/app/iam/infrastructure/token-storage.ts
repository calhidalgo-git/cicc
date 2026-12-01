import { Injectable } from '@angular/core';

@Injectable({
  providedIn: 'root',
})
export class TokenStorage {
  readonly #key = 'cicc.token';

  get(): string | null {
    return localStorage.getItem(this.#key);
  }

  set(token: string): void {
    localStorage.setItem(this.#key, token);
  }

  clear(): void {
    localStorage.removeItem(this.#key);
  }
}
