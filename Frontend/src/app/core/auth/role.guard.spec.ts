import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { Role } from '../models/role';
import { authGuard } from './auth.guard';
import { AuthService } from './auth.service';
import { roleGuard } from './role.guard';

describe('guards', () => {
  const adminRoute = { data: { roles: [Role.ADMIN] } } as unknown as ActivatedRouteSnapshot;
  const state = {} as RouterStateSnapshot;
  const run = (guard: typeof roleGuard) => TestBed.runInInjectionContext(() => guard(adminRoute, state));

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
  });

  it('envoie un visiteur vers /connexion', () => {
    expect(String(run(authGuard) as UrlTree)).toBe('/connexion');
  });

  it('interdit /admin à un USER', () => {
    TestBed.inject(AuthService).login('user@meteosphere.tn', 'secret1');
    expect(String(run(roleGuard) as UrlTree)).toBe('/app');
  });

  it('autorise un ADMIN', () => {
    TestBed.inject(AuthService).login('admin@meteosphere.tn', 'secret1');
    expect(run(roleGuard)).toBe(true);
  });
});
