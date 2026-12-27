import { Component, inject } from '@angular/core';
import { AdminForm } from '../../../../shared/components/admin-form/admin-form';
import { StationsService } from '../../services/stations.service';
import { stationsTables } from '../stations.tables';

@Component({
  selector: 'app-admin-station-form',
  imports: [AdminForm],
  templateUrl: './admin-station-form.html',
  styleUrl: './admin-station-form.css',
})
export class AdminStationForm {
  protected readonly tables = stationsTables(inject(StationsService));
}
