import { Component, inject } from '@angular/core';
import { AdminList } from '../../../../shared/components/admin-list/admin-list';
import { TripsService } from '../../services/trips.service';
import { tripsTables } from '../trips.tables';

@Component({
  selector: 'app-admin-trip-list',
  imports: [AdminList],
  templateUrl: './admin-trip-list.html',
  styleUrl: './admin-trip-list.css',
})
export class AdminTripList {
  protected readonly tables = tripsTables(inject(TripsService));
}
