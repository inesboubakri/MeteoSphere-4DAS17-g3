import { Component, inject } from '@angular/core';
import { AdminList } from '../../../../shared/components/admin-list/admin-list';
import { ReportsService } from '../../services/reports.service';
import { reportsTables } from '../reports.tables';

@Component({
  selector: 'app-admin-report-list',
  imports: [AdminList],
  templateUrl: './admin-report-list.html',
  styleUrl: './admin-report-list.css',
})
export class AdminReportList {
  protected readonly tables = reportsTables(inject(ReportsService));
}
