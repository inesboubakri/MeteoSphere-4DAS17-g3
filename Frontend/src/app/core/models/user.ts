import { Role } from './role';

export interface User {
  /** Identifiant numérique, à placer dans le jeton Keycloak. */
  userId: number;
  nom: string;
  email: string;
  role: Role;
}
