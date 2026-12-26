import { Component, computed, inject } from '@angular/core';
import { AdminForm } from '../../../../shared/components/admin-form/admin-form';
import { TripsService } from '../../services/trips.service';
import { tripsTables } from '../trips.tables';

@Component({
  selector: 'app-admin-trip-form',
  imports: [AdminForm],
  templateUrl: './admin-trip-form.html',
  styleUrl: './admin-trip-form.css',
})
export class AdminTripForm {
  private readonly service = inject(TripsService);
  // Recalculé quand les données arrivent, sinon les listes déroulantes restent vides après un rafraîchissement.
  protected readonly tables = computed(() => tripsTables(this.service));
}
