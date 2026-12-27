import { Component, inject } from '@angular/core';
import { AuthService } from '../../../../core/auth/auth.service';
import { AdminDetails } from '../../../../shared/components/admin-details/admin-details';
import { ReportsService } from '../../services/reports.service';
import { reportsTables } from '../reports.tables';

@Component({
  selector: 'app-admin-report-details',
  imports: [AdminDetails],
  templateUrl: './admin-report-details.html',
  styleUrl: './admin-report-details.css',
})
export class AdminReportDetails {
  protected readonly tables = reportsTables(inject(ReportsService), inject(AuthService));
}
