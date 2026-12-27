import { Component, inject } from '@angular/core';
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
  protected readonly tables = tripsTables(inject(TripsService));
}
