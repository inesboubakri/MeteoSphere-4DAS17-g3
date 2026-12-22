import { Component, inject } from '@angular/core';
import { AdminDetails } from '../../../../shared/components/admin-details/admin-details';
import { StationsService } from '../../services/stations.service';
import { stationsTables } from '../stations.tables';

@Component({
  selector: 'app-admin-station-details',
  imports: [AdminDetails],
  templateUrl: './admin-station-details.html',
  styleUrl: './admin-station-details.css',
})
export class AdminStationDetails {
  protected readonly tables = stationsTables(inject(StationsService));
}
