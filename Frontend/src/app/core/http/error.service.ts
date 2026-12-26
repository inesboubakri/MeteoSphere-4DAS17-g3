import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, signal } from '@angular/core';

/** Dernière erreur renvoyée par le backend, affichée en haut de la page. */
@Injectable({ providedIn: 'root' })
export class ErrorService {
  readonly message = signal('');

  show(error: HttpErrorResponse): void {
    this.message.set(this.toText(error));
  }

  /** Erreurs de validation (un message par champ), sinon un message général sous la clé ''. */
  fieldErrors(error: HttpErrorResponse): Record<string, string> {
    const body = error.error;
    const parChamp = error.status === 400 && body && typeof body === 'object' && !body.message && !body.path;
    return parChamp ? body : { '': this.toText(error) };
  }

  clear(): void {
    this.message.set('');
  }

  private toText({ status, error }: HttpErrorResponse): string {
    if (status === 0) return 'Le Gateway (port 8080) ne répond pas.';
    if (status === 401) return 'Votre session a expiré, reconnectez-vous.';
    if (status === 403) return 'Vous n’avez pas le droit de faire cette action.';
    if (typeof error === 'string' && error) return error;
    if (error?.message) return error.message;
    // Erreurs de validation des DTO : un message par champ.
    if (status === 400 && error && !error.path) return Object.values(error).join(' · ');
    return `Service indisponible (erreur ${status}).`;
  }
}
