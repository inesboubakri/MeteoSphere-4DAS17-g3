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
  private readonly service = inject(StationsService);
  protected readonly tables = stationsTables(this.service);

  constructor() {
    this.service.watch(() => this.service.load());
  }
}
