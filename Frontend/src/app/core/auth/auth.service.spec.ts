import { TestBed } from '@angular/core/testing';
import { Role } from '../models/role';
import { AuthService, userFromToken } from './auth.service';

describe('AuthService', () => {
  it('n’a aucun utilisateur ni token avant la connexion', async () => {
    const auth = TestBed.inject(AuthService);
    expect(auth.isLoggedIn()).toBe(false);
    expect(await auth.token()).toBeUndefined();
  });

  it('lit l’administrateur dans le token Keycloak', () => {
    const user = userFromToken({ name: 'Ahmed Ben Ahmed', email: 'ahmed@meteosphere.tn', userId: 1, roles: ['admin'] });
    expect(user).toEqual({ userId: 1, nom: 'Ahmed Ben Ahmed', email: 'ahmed@meteosphere.tn', role: Role.ADMIN });
  });

  it('utilise compteId pour un compte créé par inscription', () => {
    expect(userFromToken({ compteId: 1766650000000, roles: ['user'] }).userId).toBe(1766650000000);
  });

  it('donne le rôle USER quand le rôle admin est absent', () => {
    expect(userFromToken({ preferred_username: 'amine', userId: 2, roles: ['user'] }).role).toBe(Role.USER);
    expect(userFromToken({}).role).toBe(Role.USER);
  });
});
