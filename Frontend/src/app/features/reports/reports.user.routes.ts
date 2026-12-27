import { Routes } from '@angular/router';
import { ReportDetails } from './user/report-details/report-details';
import { ReportForm } from './user/report-form/report-form';
import { ReportList } from './user/report-list/report-list';
import { VigilanceMap } from './user/vigilance-map/vigilance-map';

export const REPORTS_USER_ROUTES: Routes = [
  { path: '', component: ReportList },
  { path: 'vigilance', component: VigilanceMap },
  { path: 'nouveau', component: ReportForm },
  { path: ':id', component: ReportDetails },
  { path: ':id/modifier', component: ReportForm },
];
