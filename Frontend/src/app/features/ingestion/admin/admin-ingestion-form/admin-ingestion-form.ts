import { Component, inject } from '@angular/core';
import { AdminForm } from '../../../../shared/components/admin-form/admin-form';
import { IngestionService } from '../../services/ingestion.service';
import { ingestionTables } from '../ingestion.tables';

@Component({
  selector: 'app-admin-ingestion-form',
  imports: [AdminForm],
  templateUrl: './admin-ingestion-form.html',
  styleUrl: './admin-ingestion-form.css',
})
export class AdminIngestionForm {
  protected readonly tables = ingestionTables(inject(IngestionService));
}
