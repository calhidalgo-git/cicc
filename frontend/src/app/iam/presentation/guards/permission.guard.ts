import { inject } from '@angular/core';
import { toObservable } from '@angular/core/rxjs-interop';
import { CanActivateFn, Router } from '@angular/router';
import { filter, map, take } from 'rxjs';
import { IamStore } from '../../application/iam.store';

/**
 * Opens the route only for whoever has the permission; the rest see «You do not have permission».
 * After a reload the user arrives a moment later than the token, so the guard waits for it.
 */
export function permissionGuard(permission: string): CanActivateFn {
  return () => {
    const iam = inject(IamStore);
    const router = inject(Router);
    return toObservable(iam.currentUser).pipe(
      filter((user) => user !== null || !iam.isSignedIn()),
      take(1),
      map((user) => (user?.hasPermission(permission) ? true : router.createUrlTree(['/forbidden']))),
    );
  };
}
