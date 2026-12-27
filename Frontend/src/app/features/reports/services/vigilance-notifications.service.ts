import { HttpClient } from '@angular/common/http';
import { Injectable, effect, inject, signal } from '@angular/core';
import { AuthService } from '../../../core/auth/auth.service';
import { API_URL } from '../../../core/http/api';
import { VigilanceNotification } from '../models/report.models';

/** Notifications des zones suivies, pour la cloche. Séparé de ReportsService : la cloche est sur toutes les pages. */
@Injectable({ providedIn: 'root' })
export class VigilanceNotificationsService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  readonly notifications = signal<VigilanceNotification[]>([]);

  constructor() {
    effect((onCleanup) => {
      if (!this.auth.isLoggedIn()) return;
      this.load();
      const timer = setInterval(() => this.load(), 30_000);
      onCleanup(() => clearInterval(timer));
    });
  }

  load(): void {
    this.http.get<VigilanceNotification[]>(`${API_URL}/notifications`, { params: { limit: 20 } })
      .subscribe({ next: (list) => this.notifications.set(list), error: () => undefined });
  }

  markRead(): void {
    this.http.put(`${API_URL}/notifications/lues`, null).subscribe({ next: () => this.load(), error: () => undefined });
  }
}
