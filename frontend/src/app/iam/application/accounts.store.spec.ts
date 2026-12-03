import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AccountsStore } from './accounts.store';

const ana = { id: 2, username: 'ana', fullName: 'Ana Prueba', active: true, roles: ['ROLE_EDITOR'], permissions: [] };
const beto = { id: 3, username: 'beto', fullName: '', active: true, roles: ['ROLE_PARTICIPANT'], permissions: [] };

describe('AccountsStore', () => {
  let store: AccountsStore;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    store = TestBed.inject(AccountsStore);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads the users sorted by username', () => {
    store.loadUsers();
    http.expectOne('/api/v1/users').flush([beto, ana]);

    expect(store.users().map((user) => user.username)).toEqual(['ana', 'beto']);
  });

  it('creates a user with one role and adds it to the list', () => {
    const onSaved = vi.fn();
    store.createUser({ username: 'carla', password: 'Prueba2026!', fullName: 'Carla', roles: ['ROLE_EVALUATOR'] }, onSaved);
    const request = http.expectOne('/api/v1/users');
    expect(request.request.method).toBe('POST');
    expect(request.request.body.roles).toEqual(['ROLE_EVALUATOR']);
    request.flush({ ...ana, id: 4, username: 'carla' });

    expect(onSaved).toHaveBeenCalledOnce();
    expect(store.users().map((user) => user.username)).toEqual(['carla']);
  });

  it('explains a 409 as a taken username', () => {
    store.createUser({ username: 'ana', password: 'Prueba2026!', fullName: '', roles: [] }, () => {});
    http.expectOne('/api/v1/users').flush({ detail: 'x' }, { status: 409, statusText: 'Conflict' });

    expect(store.formError()).toBe('accounts.error.username-taken');
  });

  it('deactivates an account in place', () => {
    store.loadUsers();
    http.expectOne('/api/v1/users').flush([ana]);
    store.setActive(store.users()[0], false);
    const request = http.expectOne('/api/v1/users/2/activation');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ active: false });
    request.flush({ ...ana, active: false });

    expect(store.users()[0].active).toBe(false);
  });

  it('explains a 422 as the administrator deactivating itself', () => {
    store.loadUsers();
    http.expectOne('/api/v1/users').flush([ana]);
    store.setActive(store.users()[0], false);
    http.expectOne('/api/v1/users/2/activation').flush({}, { status: 422, statusText: 'Unprocessable' });

    expect(store.users()[0].active).toBe(true);
    expect(store.rowError()).toBe('accounts.error.self-deactivation');
  });

  it('changes the own password and shows the detail of a 400', () => {
    const onSaved = vi.fn();
    store.changePassword('mala', 'Nueva2026!', onSaved);
    http
      .expectOne('/api/v1/users/me/password')
      .flush({ detail: 'La contraseña actual no es correcta.' }, { status: 400, statusText: 'Bad Request' });
    expect(store.formError()).toBe('La contraseña actual no es correcta.');

    store.changePassword('buena', 'Nueva2026!', onSaved);
    const request = http.expectOne('/api/v1/users/me/password');
    expect(request.request.body).toEqual({ currentPassword: 'buena', newPassword: 'Nueva2026!' });
    request.flush(null, { status: 204, statusText: 'No Content' });
    expect(onSaved).toHaveBeenCalledOnce();
  });
});
