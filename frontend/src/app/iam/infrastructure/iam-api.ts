import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { BaseApi } from '../../shared/infrastructure/base-api';
import { environment } from '../../../environments/environment';
import { User } from '../domain/model/user.entity';
import { UserAssembler } from './user-assembler';
import { AuthenticatedUserResource, SignInResource, UserResource } from './users-response';
import { HttpErrorResponse } from '@angular/common/http';
import { throwError } from 'rxjs';

/**
 * Why a sign-in failed. After 5 failures the API locks the username from this address and
 * answers 429 with the minutes left in `details`.
 */
export class SignInError extends Error {
  constructor(
    readonly reason: 'invalid-credentials' | 'locked' | 'unavailable',
    readonly minutes = 0,
  ) {
    super(reason);
  }
}

@Injectable({
  providedIn: 'root',
})
export class IamApi extends BaseApi {
  readonly #assembler = new UserAssembler();
  readonly #baseUrl = environment.platformProviderApiBaseUrl;

  signIn(username: string, password: string): Observable<{ user: User; token: string }> {
    const body: SignInResource = { username, password };
    return this.http
      .post<AuthenticatedUserResource>(
        `${this.#baseUrl}${environment.platformProviderTokensEndpointPath}`,
        body,
      )
      .pipe(
        map((resource) => ({
          user: this.#assembler.toEntityFromResource(resource),
          token: resource.token,
        })),
        catchError((error: HttpErrorResponse) => throwError(() => this.#toSignInError(error))),
      );
  }

  #toSignInError(error: HttpErrorResponse): SignInError {
    if (error.status === 401) return new SignInError('invalid-credentials');
    if (error.status === 429) {
      const minutes = Number.parseInt(String(error.error?.details ?? ''), 10);
      return new SignInError('locked', Number.isFinite(minutes) && minutes > 0 ? minutes : 15);
    }
    return new SignInError('unavailable');
  }

  getCurrentUser(): Observable<User> {
    return this.http
      .get<UserResource>(`${this.#baseUrl}${environment.platformProviderCurrentUserEndpointPath}`)
      .pipe(map((resource) => this.#assembler.toEntityFromResource(resource)));
  }
}
