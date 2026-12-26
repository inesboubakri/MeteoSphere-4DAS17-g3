import { HttpClient } from '@angular/common/http';
import { Injectable, effect, inject, signal } from '@angular/core';
import { AuthService } from '../../../core/auth/auth.service';
import { API_URL } from '../../../core/http/api';
import { TripAlert } from '../models/trip.models';

/** Alertes météo de mes voyages, pour la cloche. Séparé de TripsService : la cloche est sur toutes les pages. */
@Injectable({ providedIn: 'root' })
export class TripAlertsService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  readonly alerts = signal<TripAlert[]>([]);

  constructor() {
    // Une tempête annoncée par Prévisions apparaît dans la cloche sans recharger la page.
    effect((onCleanup) => {
      if (!this.auth.isLoggedIn()) return;
      this.load();
      const timer = setInterval(() => this.load(), 30_000);
      onCleanup(() => clearInterval(timer));
    });
  }

  load(): void {
    this.http.get<TripAlert[]>(`${API_URL}/trips/alerts`)
      .subscribe({ next: (list) => this.alerts.set(list), error: () => undefined });
  }

  markRead(): void {
    this.http.put(`${API_URL}/trips/alerts/lues`, null).subscribe({ next: () => this.load(), error: () => undefined });
  }
}
