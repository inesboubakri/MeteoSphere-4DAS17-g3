import { Component, computed, inject, input } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { EntityForm } from '../../../../shared/components/entity-form/entity-form';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { Row } from '../../../../shared/models/table-config';
import { TripsService } from '../../services/trips.service';
import { TRIP_FIELDS } from '../../trips.fields';

@Component({
  selector: 'app-trip-form',
  imports: [EntityForm, PageHeader],
  templateUrl: './trip-form.html',
  styleUrl: './trip-form.css',
})
export class TripForm {
  private readonly service = inject(TripsService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** Paramètre de l'URL ; absent pour un nouveau voyage. */
  readonly id = input<string>();
  protected readonly fields = TRIP_FIELDS;

  protected readonly trip = computed(() => {
    const trip = this.service.trips.find(this.id());
    return trip?.userId === this.auth.userId() ? trip : undefined;
  });
  protected readonly notFound = computed(() => !!this.id() && !this.trip());

  protected save(value: Row): void {
    const trip = this.trip();
    if (trip) {
      this.service.trips.update(trip.idTrip, value);
    } else {
      this.service.trips.add({ ...value, userId: this.auth.userId(), scoreMeteo: 70 });
    }
    this.back();
  }

  protected back(): void {
    this.router.navigateByUrl('/app/voyages');
  }
}
