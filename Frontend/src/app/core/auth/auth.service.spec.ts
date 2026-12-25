import { TestBed } from '@angular/core/testing';
import { Role } from '../models/role';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let auth: AuthService;

  beforeEach(() => {
    sessionStorage.clear();
    auth = TestBed.inject(AuthService);
  });

  it('connecte un admin et le dirige vers /admin', () => {
    expect(auth.login('admin@meteosphere.tn', 'secret1')).toBe(true);
    expect(auth.homeUrl()).toBe('/admin');
  });

  it('refuse un mot de passe de moins de 6 caractères', () => {
    expect(auth.login('user@meteosphere.tn', '123')).toBe(false);
    expect(auth.isLoggedIn()).toBe(false);
  });

  it('crée toujours un USER à l’inscription', () => {
    expect(auth.register('Lina', 'lina@test.tn')).toBe(true);
    expect(auth.currentUser()?.role).toBe(Role.USER);
    expect(auth.register('Lina', 'LINA@test.tn')).toBe(false);
  });
});
