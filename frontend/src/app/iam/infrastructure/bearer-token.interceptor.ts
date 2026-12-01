import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { environment } from '../../../environments/environment';
import { TokenStorage } from './token-storage';

export const bearerTokenInterceptor: HttpInterceptorFn = (request, next) => {
  const tokenStorage = inject(TokenStorage);
  const router = inject(Router);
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
        router.navigate(['/sign-in'], { queryParams: { expired: 1 } }).then();
      }
      return throwError(() => error);
    }),
  );
};
