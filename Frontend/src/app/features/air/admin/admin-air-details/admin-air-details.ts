import { Component, inject } from '@angular/core';
import { AdminDetails } from '../../../../shared/components/admin-details/admin-details';
import { AirService } from '../../services/air.service';
import { airTables } from '../air.tables';

@Component({
  selector: 'app-admin-air-details',
  imports: [AdminDetails],
  templateUrl: './admin-air-details.html',
  styleUrl: './admin-air-details.css',
})
export class AdminAirDetails {
  protected readonly tables = airTables(inject(AirService));
}
