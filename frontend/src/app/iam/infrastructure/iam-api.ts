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
        catchError((error: HttpErrorResponse) =>
          throwError(() => new Error(error.status === 401 ? 'invalid-credentials' : 'unavailable')),
        ),
      );
  }

  getCurrentUser(): Observable<User> {
    return this.http
      .get<UserResource>(`${this.#baseUrl}${environment.platformProviderCurrentUserEndpointPath}`)
      .pipe(map((resource) => this.#assembler.toEntityFromResource(resource)));
  }
}
