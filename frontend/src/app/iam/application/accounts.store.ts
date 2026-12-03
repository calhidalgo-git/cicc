import { HttpErrorResponse } from '@angular/common/http';
import { inject, Injectable, signal } from '@angular/core';
import { Role } from '../domain/model/role.entity';
import { UserAccount } from '../domain/model/user-account.entity';
import { AccountsApi, CreateUserResource } from '../infrastructure/accounts-api';
import { problemDetail } from '../../shared/infrastructure/file-download';

/** Accounts and roles for the administrator, and the change of the own password. */
@Injectable({
  providedIn: 'root',
})
export class AccountsStore {
  readonly #api = inject(AccountsApi);
  #sessionGeneration = 0;

  readonly #usersSignal = signal<UserAccount[]>([]);
  readonly users = this.#usersSignal.asReadonly();
  readonly #rolesSignal = signal<Role[]>([]);
  readonly roles = this.#rolesSignal.asReadonly();
  readonly #loadingSignal = signal(false);
  readonly loading = this.#loadingSignal.asReadonly();
  readonly #errorSignal = signal<string | null>(null);
  readonly error = this.#errorSignal.asReadonly();

  readonly #savingSignal = signal(false);
  readonly saving = this.#savingSignal.asReadonly();
  readonly #formErrorSignal = signal<string | null>(null);
  /** Error of the open form: the `detail` of the API, or a translation key. */
  readonly formError = this.#formErrorSignal.asReadonly();
  readonly #rowErrorSignal = signal<string | null>(null);
  /** Error of the last activation change in the table. */
  readonly rowError = this.#rowErrorSignal.asReadonly();
  readonly #togglingSignal = signal<number | null>(null);
  readonly toggling = this.#togglingSignal.asReadonly();

  loadUsers(): void {
    const generation = this.#sessionGeneration;
    this.#loadingSignal.set(true);
    this.#errorSignal.set(null);
    this.#api.getUsers().subscribe({
      next: (users) => {
        if (generation !== this.#sessionGeneration) return;
        this.#usersSignal.set([...users].sort((a, b) => a.username.localeCompare(b.username)));
        this.#loadingSignal.set(false);
      },
      error: (error: HttpErrorResponse) => this.#fail(generation, error, 'accounts.error.load-users'),
    });
  }

  loadRoles(): void {
    const generation = this.#sessionGeneration;
    this.#loadingSignal.set(true);
    this.#errorSignal.set(null);
    this.#api.getRoles().subscribe({
      next: (roles) => {
        if (generation !== this.#sessionGeneration) return;
        this.#rolesSignal.set(roles);
        this.#loadingSignal.set(false);
      },
      error: (error: HttpErrorResponse) => this.#fail(generation, error, 'accounts.error.load-roles'),
    });
  }

  clearFormError(): void {
    this.#formErrorSignal.set(null);
  }

  createUser(body: CreateUserResource, onSaved: () => void): void {
    if (this.#savingSignal()) return;
    const generation = this.#sessionGeneration;
    this.#savingSignal.set(true);
    this.#formErrorSignal.set(null);
    this.#api.createUser(body).subscribe({
      next: (user) => {
        if (generation !== this.#sessionGeneration) return;
        this.#savingSignal.set(false);
        this.#usersSignal.update((users) =>
          [...users, user].sort((a, b) => a.username.localeCompare(b.username)),
        );
        onSaved();
      },
      error: (error: HttpErrorResponse) => {
        if (generation !== this.#sessionGeneration) return;
        this.#savingSignal.set(false);
        this.#formErrorSignal.set(
          error.status === 409
            ? 'accounts.error.username-taken'
            : (problemDetail(error) ?? this.#formatError(error, 'accounts.error.save')),
        );
      },
    });
  }

  /** Activates or deactivates an account. 422 means the administrator tried to deactivate itself. */
  setActive(user: UserAccount, active: boolean): void {
    if (this.#togglingSignal() !== null || user.active === active) return;
    const generation = this.#sessionGeneration;
    this.#togglingSignal.set(user.id);
    this.#rowErrorSignal.set(null);
    this.#api.setActivation(user.id, active).subscribe({
      next: () => {
        if (generation !== this.#sessionGeneration) return;
        this.#togglingSignal.set(null);
        this.#usersSignal.update((users) => users.map((item) => (item.id === user.id ? item.withActive(active) : item)));
      },
      error: (error: HttpErrorResponse) => {
        if (generation !== this.#sessionGeneration) return;
        this.#togglingSignal.set(null);
        this.#rowErrorSignal.set(
          error.status === 422
            ? 'accounts.error.self-deactivation'
            : (problemDetail(error) ?? this.#formatError(error, 'accounts.error.save')),
        );
      },
    });
  }

  changePassword(currentPassword: string, newPassword: string, onSaved: () => void): void {
    if (this.#savingSignal()) return;
    const generation = this.#sessionGeneration;
    this.#savingSignal.set(true);
    this.#formErrorSignal.set(null);
    this.#api.changePassword({ currentPassword, newPassword }).subscribe({
      next: () => {
        if (generation !== this.#sessionGeneration) return;
        this.#savingSignal.set(false);
        onSaved();
      },
      error: (error: HttpErrorResponse) => {
        if (generation !== this.#sessionGeneration) return;
        this.#savingSignal.set(false);
        this.#formErrorSignal.set(problemDetail(error) ?? this.#formatError(error, 'accounts.error.password'));
      },
    });
  }

  reset(): void {
    this.#sessionGeneration += 1;
    this.#usersSignal.set([]);
    this.#rolesSignal.set([]);
    this.#loadingSignal.set(false);
    this.#errorSignal.set(null);
    this.#savingSignal.set(false);
    this.#formErrorSignal.set(null);
    this.#rowErrorSignal.set(null);
    this.#togglingSignal.set(null);
  }

  #fail(generation: number, error: HttpErrorResponse, fallback: string): void {
    if (generation !== this.#sessionGeneration) return;
    this.#errorSignal.set(this.#formatError(error, fallback));
    this.#loadingSignal.set(false);
  }

  #formatError(error: HttpErrorResponse, fallback: string): string {
    if (error.status === 403) return 'accounts.error.forbidden';
    if (error.status === 404) return 'accounts.error.not-found';
    return fallback;
  }
}
