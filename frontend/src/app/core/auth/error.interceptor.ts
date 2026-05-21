import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';

import { AuthService } from './auth.service';

/**
 * On 401: try refresh once, then retry the original request. If refresh
 * itself fails (or this WAS a refresh call), bounce to /login.
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const auth   = inject(AuthService);
  const router = inject(Router);

  return next(req).pipe(
    catchError((err: HttpErrorResponse) => {
      // No retry for the refresh endpoint or login itself
      const isRefresh = req.url.includes('/auth/refresh') || req.url.includes('/auth/login');

      if (err.status === 401 && !isRefresh && auth.isLoggedIn()) {
        return auth.refresh().pipe(
          switchMap(() => next(req.clone({
            setHeaders: { Authorization: `Bearer ${auth.accessToken()}` }
          }))),
          catchError(refreshErr => {
            auth.logout();
            router.navigateByUrl('/login');
            return throwError(() => refreshErr);
          })
        );
      }

      return throwError(() => err);
    })
  );
};
