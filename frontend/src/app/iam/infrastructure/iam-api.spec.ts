import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { IamApi, SignInError } from './iam-api';

describe('IamApi sign-in errors', () => {
  let api: IamApi;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    api = TestBed.inject(IamApi);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  const failWith = (status: number, body: object): SignInError => {
    let error: SignInError | undefined;
    api.signIn('persona', 'clave-ficticia').subscribe({ error: (err) => (error = err) });
    http.expectOne('/api/v1/tokens').flush(body, { status, statusText: 'Error' });
    return error!;
  };

  it('a 401 is wrong credentials', () => {
    expect(failWith(401, { code: 'UNAUTHORIZED' }).reason).toBe('invalid-credentials');
  });

  it('a 429 is a lock with the minutes the API sends', () => {
    const error = failWith(429, { code: 'TOO_MANY_REQUESTS', details: '12' });
    expect(error.reason).toBe('locked');
    expect(error.minutes).toBe(12);
  });

  it('a 429 without minutes locks for 15, and anything else is unavailable', () => {
    expect(failWith(429, {}).minutes).toBe(15);
    expect(failWith(503, {}).reason).toBe('unavailable');
  });
});
