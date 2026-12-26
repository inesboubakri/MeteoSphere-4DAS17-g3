import { HttpErrorResponse } from '@angular/common/http';
import { inject, signal } from '@angular/core';
import { isObservable } from 'rxjs';
import { ErrorService } from '../../core/http/error.service';

/** Erreurs du backend : un message par champ ; la clé '' est un message général. */
export type FormErrors = Record<string, string>;

/** Envoi d'un formulaire : il reste ouvert, avec la saisie, tant que le backend n'a pas accepté. */
export class Submission {
  private readonly errorService = inject(ErrorService);
  readonly errors = signal<FormErrors>({});
  readonly saving = signal(false);

  reset(): void {
    this.errors.set({});
    this.saving.set(false);
  }

  send(result: unknown, done: () => void): void {
    this.errors.set({});
    if (!isObservable(result)) {
      done();
      return;
    }
    this.saving.set(true);
    result.subscribe({
      next: () => {
        this.saving.set(false);
        done();
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        this.errors.set(this.errorService.fieldErrors(error));
        // Le message est montré dans le formulaire, pas en plus en haut de la page.
        this.errorService.clear();
      },
    });
  }
}
