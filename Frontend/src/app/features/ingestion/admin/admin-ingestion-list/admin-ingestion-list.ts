import { Component, inject } from '@angular/core';
import { AdminList } from '../../../../shared/components/admin-list/admin-list';
import { IngestionService } from '../../services/ingestion.service';
import { ingestionTables } from '../ingestion.tables';

@Component({
  selector: 'app-admin-ingestion-list',
  imports: [AdminList],
  templateUrl: './admin-ingestion-list.html',
  styleUrl: './admin-ingestion-list.css',
})
export class AdminIngestionList {
  protected readonly tables = ingestionTables(inject(IngestionService));
}
