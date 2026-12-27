import { Routes } from '@angular/router';
import { AdminReportDetails } from './admin/admin-report-details/admin-report-details';
import { AdminReportForm } from './admin/admin-report-form/admin-report-form';
import { AdminReportList } from './admin/admin-report-list/admin-report-list';

export const REPORTS_ADMIN_ROUTES: Routes = [
  { path: '', component: AdminReportList },
  { path: ':entity/nouveau', component: AdminReportForm },
  { path: ':entity/:id', component: AdminReportDetails },
  { path: ':entity/:id/modifier', component: AdminReportForm },
];
