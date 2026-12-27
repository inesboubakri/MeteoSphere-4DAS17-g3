import { Component, inject } from '@angular/core';
import { AuthService } from '../../../../core/auth/auth.service';
import { AdminForm } from '../../../../shared/components/admin-form/admin-form';
import { ReportsService } from '../../services/reports.service';
import { reportsTables } from '../reports.tables';

@Component({
  selector: 'app-admin-report-form',
  imports: [AdminForm],
  templateUrl: './admin-report-form.html',
  styleUrl: './admin-report-form.css',
})
export class AdminReportForm {
  protected readonly tables = reportsTables(inject(ReportsService), inject(AuthService));
}
