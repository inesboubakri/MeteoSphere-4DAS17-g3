import { Component, inject } from '@angular/core';
import { AdminDetails } from '../../../../shared/components/admin-details/admin-details';
import { TripsService } from '../../services/trips.service';
import { tripsTables } from '../trips.tables';

@Component({
  selector: 'app-admin-trip-details',
  imports: [AdminDetails],
  templateUrl: './admin-trip-details.html',
  styleUrl: './admin-trip-details.css',
})
export class AdminTripDetails {
  protected readonly tables = tripsTables(inject(TripsService));
}
