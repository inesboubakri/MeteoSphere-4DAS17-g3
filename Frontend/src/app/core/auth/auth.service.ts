
import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { Role } from '../models/role';
import { User } from '../models/user';

@Injectable({ providedIn: 'root' })
export class AuthService {

  private readonly keycloak = new Keycloak({
    url: 'http://localhost:8180',
    realm: 'MeteoSphere',
    clientId: 'angular'
  });

  private readonly current = signal<User | null>(null);

  readonly currentUser = this.current.asReadonly();
  readonly isLoggedIn = computed(() => this.current() !== null);
  readonly isAdmin = computed(() => this.current()?.role === Role.ADMIN);
  readonly userId = computed(() => this.current()?.userId ?? 0);

  private initialized = false;

  /**
   * Initialise Keycloak au démarrage de l'application.
   */
  async init(): Promise<void> {
    if (this.initialized) {
      return;
    }

    const authenticated = await this.keycloak.init({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      checkLoginIframe: false
    });

    this.initialized = true;

    if (authenticated) {
      await this.loadUser();
    }
  }

  /**
   * Récupère l'identité et le rôle depuis le token.
   */
  private async loadUser(): Promise<void> {
    const token = this.keycloak.tokenParsed as
      | (typeof this.keycloak.tokenParsed & {
          userId?: number | string;
          roles?: string[];
          preferred_username?: string;
          name?: string;
        })
      | undefined;

    if (!token) {
      this.current.set(null);
      return;
    }

    const roles = token.roles ?? [];

    let role: Role;

    if (roles.includes('admin')) {
      role = Role.ADMIN;
    } else if (roles.includes('user')) {
      role = Role.USER;
    } else {
      this.current.set(null);
      return;
    }

    let nom = token.name || token.preferred_username || 'Utilisateur';
    let email = token['email'] || '';

    try {
      const profile = await this.keycloak.loadUserProfile();
      nom = [profile.firstName, profile.lastName].filter(Boolean).join(' ') || nom;
      email = profile.email || email;
    } catch {
      // Le token reste utilisable même si le profil est indisponible.
    }

    this.current.set({
      userId: Number(token.userId) || 0,
      nom,
      email,
      role
    });
  }

  /**
   * Redirige vers la page de connexion Keycloak.
   */
  async login(): Promise<void> {
    await this.keycloak.login({
      redirectUri: window.location.origin
    });
  }

  /**
   * Redirige vers l'inscription Keycloak.
   */
  async register(): Promise<void> {
    await this.keycloak.register({
      redirectUri: window.location.origin
    });
  }

  /**
   * Déconnexion Keycloak.
   */
  async logout(): Promise<void> {
    this.current.set(null);

    await this.keycloak.logout({
      redirectUri: window.location.origin
    });
  }

  /**
   * Retourne l'URL d'accueil selon le rôle.
   */
  homeUrl(): string {
    return this.isAdmin() ? '/admin' : '/app';
  }

  /**
   * Retourne le token courant.
   */
  async getToken(): Promise<string | undefined> {
    if (!this.keycloak.authenticated) {
      return undefined;
    }

    try {
      await this.keycloak.updateToken(30);
      return this.keycloak.token;
    } catch {
      return undefined;
    }
  }

  /**
   * Met à jour le nom affiché localement.
   * La modification permanente du profil sera traitée séparément.
   */
  updateName(nom: string): void {
    const user = this.current();

    if (user) {
      this.current.set({ ...user, nom });
    }
  }
}

