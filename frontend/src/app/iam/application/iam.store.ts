import { computed, inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { IamApi } from '../infrastructure/iam-api';
import { TokenStorage } from '../infrastructure/token-storage';
import { User } from '../domain/model/user.entity';

@Injectable({
  providedIn: 'root',
})
export class IamStore {
  readonly #iamApi = inject(IamApi);
  readonly #tokenStorage = inject(TokenStorage);
  readonly #router = inject(Router);
  readonly #currentUserSignal = signal<User | null>(null);
  readonly currentUser = this.#currentUserSignal.asReadonly();
  readonly #tokenSignal = signal<string | null>(this.#tokenStorage.get());
  readonly isSignedIn = computed(() => this.#tokenSignal() !== null);
  readonly #loadingSignal = signal<boolean>(false);
  readonly loading = this.#loadingSignal.asReadonly();
  readonly #errorSignal = signal<string | null>(null);
  readonly error = this.#errorSignal.asReadonly();

  constructor() {
    if (this.#tokenSignal()) {
      this.#loadCurrentUser();
    }
  }

  hasPermission(permission: string): boolean {
    return this.currentUser()?.hasPermission(permission) ?? false;
  }

  signIn(username: string, password: string, returnUrl: string): void {
    this.#loadingSignal.set(true);
    this.#errorSignal.set(null);
    this.#iamApi.signIn(username, password).subscribe({
      next: ({ user, token }) => {
        this.#tokenStorage.set(token);
        this.#tokenSignal.set(token);
        this.#currentUserSignal.set(user);
        this.#loadingSignal.set(false);
        this.#router.navigateByUrl(returnUrl || '/dashboard').then();
      },
      error: (err: Error) => {
        this.#errorSignal.set(`iam.sign-in.error.${err.message}`);
        this.#loadingSignal.set(false);
      },
    });
  }

  signOut(): void {
    this.clearSession();
    this.#router.navigate(['/sign-in']).then();
  }

  clearSession(): void {
    this.#tokenStorage.clear();
    this.#tokenSignal.set(null);
    this.#currentUserSignal.set(null);
  }

  #loadCurrentUser(): void {
    this.#iamApi.getCurrentUser().subscribe({
      next: (user) => this.#currentUserSignal.set(user),
      error: () => this.clearSession(),
    });
  }
}
