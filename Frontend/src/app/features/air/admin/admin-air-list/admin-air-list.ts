import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminList } from '../../../../shared/components/admin-list/admin-list';
import { AirService } from '../../services/air.service';
import { airTables } from '../air.tables';

@Component({
  selector: 'app-admin-air-list',
  imports: [AdminList, RouterLink],
  templateUrl: './admin-air-list.html',
  styleUrl: './admin-air-list.css',
})
export class AdminAirList {
  protected readonly tables = airTables(inject(AirService));
}
