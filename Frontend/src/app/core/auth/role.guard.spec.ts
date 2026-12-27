import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  RouterStateSnapshot,
  UrlTree,
  provideRouter
} from '@angular/router';

import { Role } from '../models/role';
import { User } from '../models/user';
import { authGuard } from './auth.guard';
import { AuthService } from './auth.service';
import { roleGuard } from './role.guard';

describe('guards', () => {
  const adminRoute = {
    data: { roles: [Role.ADMIN] }
  } as unknown as ActivatedRouteSnapshot;

  const state = {} as RouterStateSnapshot;

  let loggedIn: boolean;
  let currentUser: User | null;

  const mockAuth = {
    isLoggedIn: () => loggedIn,
    currentUser: () => currentUser,
    homeUrl: () => '/app'
  };

  const run = (guard: any) =>
    TestBed.runInInjectionContext(() => guard(adminRoute, state));

  beforeEach(() => {
    loggedIn = false;
    currentUser = null;

    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: mockAuth
        }
      ]
    });
  });

  it('envoie un visiteur vers /connexion', () => {
    expect(String(run(authGuard) as UrlTree)).toBe('/connexion');
  });

  it('interdit /admin à un USER', () => {
    loggedIn = true;

    currentUser = {
      userId: 1,
      nom: 'Utilisateur',
      email: 'user@meteosphere.tn',
      role: Role.USER
    };

    expect(String(run(roleGuard) as UrlTree)).toBe('/app');
  });

  it('autorise un ADMIN', () => {
    loggedIn = true;

    currentUser = {
      userId: 2,
      nom: 'Administrateur',
      email: 'admin@meteosphere.tn',
      role: Role.ADMIN
    };

    expect(run(roleGuard)).toBe(true);
  });
});
