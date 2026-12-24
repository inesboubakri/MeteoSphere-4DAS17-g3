import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { Role } from '../models/role';
import { authGuard } from './auth.guard';
import { AuthService } from './auth.service';
import { roleGuard } from './role.guard';

/** Simule un utilisateur déjà connecté avec Keycloak. */
function connect(role: Role): void {
  const auth = TestBed.inject(AuthService) as unknown as { current: { set(user: object): void } };
  auth.current.set({ userId: 1, nom: 'Test', email: 'test@meteosphere.tn', role });
}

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
    connect(Role.USER);
    expect(String(run(roleGuard) as UrlTree)).toBe('/app');
  });

  it('autorise un ADMIN', () => {
    connect(Role.ADMIN);
    expect(run(roleGuard)).toBe(true);
  });
});
