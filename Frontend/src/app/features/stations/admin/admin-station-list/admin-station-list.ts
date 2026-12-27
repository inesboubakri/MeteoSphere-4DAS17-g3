import { Component, inject } from '@angular/core';
import { AdminList } from '../../../../shared/components/admin-list/admin-list';
import { StationsService } from '../../services/stations.service';
import { stationsTables } from '../stations.tables';

@Component({
  selector: 'app-admin-station-list',
  imports: [AdminList],
  templateUrl: './admin-station-list.html',
  styleUrl: './admin-station-list.css',
})
export class AdminStationList {
  protected readonly tables = stationsTables(inject(StationsService));
}
