import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { ConfirmDialog } from '../../../../shared/components/confirm-dialog/confirm-dialog';
import { Icon } from '../../../../shared/components/icon/icon';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { TripsService } from '../../services/trips.service';
import { Landscape } from '../landscape/landscape';

@Component({
  selector: 'app-trip-list',
  imports: [ConfirmDialog, DatePipe, Icon, Landscape, PageHeader, RouterLink, StatusBadge],
  templateUrl: './trip-list.html',
  styleUrl: './trip-list.css',
})
export class TripList {
  private readonly service = inject(TripsService);
  private readonly auth = inject(AuthService);

  protected readonly deleting = signal<string | null>(null);
  /** « Mes voyages » : uniquement ceux de l'utilisateur connecté, le plus récent d'abord. */
  protected readonly trips = computed(() =>
    this.service.trips.all()
      .filter((t) => t.userId === this.auth.userId())
      .sort((a, b) => b.dateDebut.localeCompare(a.dateDebut))
      .map((trip) => {
        const places = this.service.stopsOf(trip.idTrip).map((stop) => this.service.destinations.find(stop.idDestination)).filter((d) => !!d);
        return { trip, places: places.map((d) => d.nom).join(', '), type: places[0]?.type ?? 'VILLE' };
      }),
  );

  protected confirmDelete(): void {
    const id = this.deleting();
    if (id !== null) this.service.removeTrip(id);
    this.deleting.set(null);
  }
}
