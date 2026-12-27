import { Component, inject } from '@angular/core';
import { AdminDetails } from '../../../../shared/components/admin-details/admin-details';
import { IngestionService } from '../../services/ingestion.service';
import { ingestionTables } from '../ingestion.tables';

@Component({
  selector: 'app-admin-ingestion-details',
  imports: [AdminDetails],
  templateUrl: './admin-ingestion-details.html',
  styleUrl: './admin-ingestion-details.css',
})
export class AdminIngestionDetails {
  protected readonly service = inject(IngestionService);
  protected readonly tables = ingestionTables(this.service);

  constructor() { this.service.loadAdminData(); }
}
