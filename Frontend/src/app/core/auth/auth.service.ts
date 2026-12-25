import { Injectable, computed, signal } from '@angular/core';
import Keycloak, { KeycloakTokenParsed } from 'keycloak-js';
import { Role } from '../models/role';
import { User } from '../models/user';

/** Construit l'utilisateur à partir du token Keycloak (rôles du client air-et-sante, userId, ou compteId après une inscription). */
export function userFromToken(token: KeycloakTokenParsed): User {
  const roles: string[] = token['roles'] ?? [];
  return {
    userId: Number(token['userId'] ?? token['compteId'] ?? 0),
    nom: token['name'] ?? token['preferred_username'] ?? '',
    email: token['email'] ?? '',
    role: roles.includes('admin') ? Role.ADMIN : Role.USER,
  };
}

/** Authentification avec Keycloak (http://localhost:8180). */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = new Keycloak({ url: 'http://localhost:8180', realm: 'MeteoSphere', clientId: 'angular' });
  private readonly current = signal<User | null>(null);

  readonly currentUser = this.current.asReadonly();
  readonly isLoggedIn = computed(() => this.current() !== null);
  readonly isAdmin = computed(() => this.current()?.role === Role.ADMIN);
  readonly userId = computed(() => this.current()?.userId ?? 0);

  /** Au démarrage : récupère la session Keycloak si elle existe déjà. */
  async init(): Promise<void> {
    try {
      const loggedIn = await this.keycloak.init({
        onLoad: 'check-sso',
        silentCheckSsoRedirectUri: `${location.origin}/silent-check-sso.html`,
        checkLoginIframe: false,
        pkceMethod: 'S256',
      });
      this.current.set(loggedIn && this.keycloak.tokenParsed ? userFromToken(this.keycloak.tokenParsed) : null);
    } catch {
      console.error('Keycloak (http://localhost:8180) ne répond pas.');
    }
  }

  /** Redirige vers la page de connexion Keycloak. */
  login(): void {
    this.keycloak.login({ redirectUri: `${location.origin}/connexion` });
  }

  /** Redirige vers la page d'inscription Keycloak ; au retour, l'utilisateur est connecté. */
  register(): void {
    this.keycloak.register({ redirectUri: `${location.origin}/connexion` });
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: `${location.origin}/` });
  }

  /** Page Keycloak pour modifier son nom, son email ou son mot de passe. */
  manageAccount(): void {
    this.keycloak.accountManagement();
  }

  /** Token à jour (renouvelé s'il expire dans moins de 30 secondes). */
  async token(): Promise<string | undefined> {
    if (!this.keycloak.authenticated) {
      return undefined;
    }
    try {
      await this.keycloak.updateToken(30);
    } catch {
      this.current.set(null);
      return undefined;
    }
    return this.keycloak.token;
  }

  /** Page d'accueil selon le rôle. */
  homeUrl(): string {
    return this.isAdmin() ? '/admin' : '/app';
  }
}
