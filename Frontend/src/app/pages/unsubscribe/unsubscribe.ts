import { Component, inject, input, signal } from '@angular/core';
import { AirService } from '../../features/air/services/air.service';

/** Lien « Ne plus m'alerter » d'un email. Un bouton évite qu'un antivirus qui ouvre les liens désabonne la personne. */
@Component({
  selector: 'app-unsubscribe',
  templateUrl: './unsubscribe.html',
  styleUrl: './unsubscribe.css',
})
export class Unsubscribe {
  private readonly service = inject(AirService);
  readonly jeton = input<string>();
  protected readonly done = signal(false);

  protected confirm(): void {
    this.service.seDesabonner(this.jeton() ?? '').subscribe({ next: () => this.done.set(true), error: () => undefined });
  }
}
