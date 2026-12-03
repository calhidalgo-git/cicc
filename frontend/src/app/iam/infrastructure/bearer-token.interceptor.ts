import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject, Injector } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { TokenStorage } from './token-storage';
import { IamStore } from '../application/iam.store';

export const bearerTokenInterceptor: HttpInterceptorFn = (request, next) => {
  const tokenStorage = inject(TokenStorage);
  const router = inject(Router);
  // IamStore is read only after a 401: injecting it here would be circular (it calls the API when created).
  const injector = inject(Injector);
  const token = tokenStorage.get();
  const isApi = request.url.startsWith(environment.platformProviderApiBaseUrl);
  const isSignIn = request.url.endsWith(environment.platformProviderTokensEndpointPath);
  const authorized =
    token && isApi && !isSignIn
      ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
      : request;
  return next(authorized).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401 && isApi && !isSignIn) {
        tokenStorage.clear();
        injector.get(IamStore).clearSession();
        router.navigate(['/sign-in'], { queryParams: { expired: 1 } }).then();
      }
      return throwError(() => error);
    }),
  );
};
