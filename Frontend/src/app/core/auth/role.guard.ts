import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from '../models/role';
import { AuthService } from './auth.service';

/** Utilisation : data: { roles: [Role.ADMIN] } sur la route. */
export const roleGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const roles: Role[] = route.data['roles'] ?? [];
  const user = auth.currentUser();
  if (user && roles.includes(user.role)) {
    return true;
  }
  return inject(Router).createUrlTree([user ? auth.homeUrl() : '/connexion']);
};
