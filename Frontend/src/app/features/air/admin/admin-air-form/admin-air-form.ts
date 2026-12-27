import { Component, inject } from '@angular/core';
import { AdminForm } from '../../../../shared/components/admin-form/admin-form';
import { AirService } from '../../services/air.service';
import { airTables } from '../air.tables';

@Component({
  selector: 'app-admin-air-form',
  imports: [AdminForm],
  templateUrl: './admin-air-form.html',
  styleUrl: './admin-air-form.css',
})
export class AdminAirForm {
  protected readonly tables = airTables(inject(AirService));
}
