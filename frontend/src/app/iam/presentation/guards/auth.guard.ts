import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { IamStore } from '../../application/iam.store';

export const authGuard: CanActivateFn = (_route, state) => {
  const store = inject(IamStore);
  const router = inject(Router);
  if (store.isSignedIn()) {
    return true;
  }
  return router.createUrlTree(['/sign-in'], { queryParams: { returnUrl: state.url } });
};
