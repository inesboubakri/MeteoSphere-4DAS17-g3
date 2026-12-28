import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, output, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AirService } from '../../../features/air/services/air.service';
import { VigilanceNotificationsService } from '../../../features/reports/services/vigilance-notifications.service';
import { TripAlertsService } from '../../../features/trips/services/trip-alerts.service';
import { toLabel } from '../../models/table-config';
import { AuthService } from '../../../core/auth/auth.service';
import { MenuItem } from '../../../core/navigation/menu.config';
import { Icon } from '../icon/icon';

type Panel = 'menu' | 'notifications';

/** mode « public » : barre flottante avec liens ; mode « app » : barre du haut connectée. */
@Component({
  selector: 'app-navbar',
  imports: [DatePipe, Icon, RouterLink, RouterLinkActive],
  templateUrl: './navbar.html',
  styleUrl: './navbar.css',
})
export class Navbar {
  readonly mode = input<'public' | 'app'>('app');
  readonly items = input<MenuItem[]>([]);
  readonly menuToggled = output<void>();

  protected readonly auth = inject(AuthService);
  protected readonly air = inject(AirService);
  protected readonly trips = inject(TripAlertsService);
  protected readonly vigilance = inject(VigilanceNotificationsService);
  private readonly router = inject(Router);
  protected readonly toLabel = toLabel;
  protected readonly unread = computed(() =>
    [...this.air.notifications(), ...this.trips.alerts(), ...this.vigilance.notifications()].filter((n) => !n.lue).length);

  protected readonly today = new Date();
  protected readonly panel = signal<Panel | null>(null);
  protected readonly query = signal('');
  protected readonly initials = computed(() =>
    (this.auth.currentUser()?.nom ?? '?').split(' ').map((word) => word[0]).slice(0, 2).join(''),
  );
  protected readonly firstName = computed(() => (this.auth.currentUser()?.nom ?? '').split(' ')[0]);
  /** La recherche propose les pages du menu. */
  protected readonly results = computed(() => {
    const term = this.query().trim().toLowerCase();
    return term ? this.items().filter((item) => item.label.toLowerCase().includes(term)) : [];
  });

  protected toggle(panel: Panel): void {
    const closing = this.panel();
    this.panel.set(closing === panel ? null : panel);
    // Marquées comme lues à la fermeture, pour voir lesquelles sont nouvelles.
    if (closing !== 'notifications') return;
    if (this.air.notifications().some((n) => !n.lue)) this.air.marquerNotificationsLues();
    if (this.trips.alerts().some((a) => !a.lue)) this.trips.markRead();
    if (this.vigilance.notifications().some((n) => !n.lue)) this.vigilance.markRead();
  }

  protected go(path: string): void {
    this.query.set('');
    this.router.navigateByUrl(path);
  }

  protected openFirstResult(): void {
    const first = this.results()[0];
    if (first) this.go(first.path);
  }
}
