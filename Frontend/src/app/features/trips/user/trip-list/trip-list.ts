import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { ConfirmDialog } from '../../../../shared/components/confirm-dialog/confirm-dialog';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { TripsService } from '../../services/trips.service';

@Component({
  selector: 'app-trip-list',
  imports: [ConfirmDialog, DatePipe, PageHeader, RouterLink, StatusBadge],
  templateUrl: './trip-list.html',
  styleUrl: './trip-list.css',
})
export class TripList {
  protected readonly service = inject(TripsService);
  private readonly auth = inject(AuthService);

  protected readonly deleting = signal<string | null>(null);
  /** « Mes voyages » : uniquement ceux de l'utilisateur connecté. */
  protected readonly trips = computed(() => this.service.trips.all().filter((t) => t.userId === this.auth.userId()));

  protected confirmDelete(): void {
    const id = this.deleting();
    if (id !== null) this.service.removeTrip(id);
    this.deleting.set(null);
  }
}
