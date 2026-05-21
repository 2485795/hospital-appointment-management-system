import { CanActivateFn, Router } from '@angular/router';
import { inject } from '@angular/core';
import { AuthService } from './auth.service';
import { Role } from '../models/models';

export const roleGuard = (allowed: Role[]): CanActivateFn => {
  return () => {
    const auth   = inject(AuthService);
    const router = inject(Router);

    if (auth.hasRole(allowed)) return true;

    router.navigateByUrl(auth.homeRoute());
    return false;
  };
};
