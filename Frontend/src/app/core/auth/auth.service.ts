import { Injectable, computed, signal } from '@angular/core';
import { Role } from '../models/role';
import { User } from '../models/user';

const SESSION_KEY = 'meteosphere.user';

/**
 * Authentification simulée. Toute la logique est ici pour pouvoir
 * la remplacer plus tard par Keycloak (http://localhost:8180).
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly users = signal<User[]>([
    { userId: 1, nom: 'Admin MeteoSphere', email: 'admin@meteosphere.tn', role: Role.ADMIN },
    { userId: 2, nom: 'Sami Ben Ali', email: 'user@meteosphere.tn', role: Role.USER },
  ]);

  private readonly current = signal<User | null>(this.restore());

  readonly currentUser = this.current.asReadonly();
  readonly isLoggedIn = computed(() => this.current() !== null);
  readonly isAdmin = computed(() => this.current()?.role === Role.ADMIN);
  readonly userId = computed(() => this.current()?.userId ?? 0);

  /** Renvoie false si l'email est inconnu ou le mot de passe trop court. */
  login(email: string, password: string): boolean {
    const user = this.users().find((u) => u.email === email.trim().toLowerCase());
    if (!user || password.length < 6) {
      return false;
    }
    this.setSession(user);
    return true;
  }

  /** L'inscription crée toujours un USER. Renvoie false si l'email existe déjà. */
  register(nom: string, email: string): boolean {
    const normalized = email.trim().toLowerCase();
    if (this.users().some((u) => u.email === normalized)) {
      return false;
    }
    const userId = Math.max(...this.users().map((u) => u.userId)) + 1;
    const user: User = { userId, nom, email: normalized, role: Role.USER };
    this.users.update((list) => [...list, user]);
    this.setSession(user);
    return true;
  }

  updateName(nom: string): void {
    const user = this.current();
    if (!user) {
      return;
    }
    const updated = { ...user, nom };
    this.users.update((list) => list.map((u) => (u.userId === user.userId ? updated : u)));
    this.setSession(updated);
  }

  logout(): void {
    this.current.set(null);
    sessionStorage.removeItem(SESSION_KEY);
  }

  /** Page d'accueil selon le rôle. */
  homeUrl(): string {
    return this.isAdmin() ? '/admin' : '/app';
  }

  private setSession(user: User): void {
    this.current.set(user);
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(user));
  }

  /** Garde l'utilisateur connecté après un rechargement de la page. */
  private restore(): User | null {
    const saved = sessionStorage.getItem(SESSION_KEY);
    return saved ? (JSON.parse(saved) as User) : null;
  }
}
