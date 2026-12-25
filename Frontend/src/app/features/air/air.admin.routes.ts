import { Routes } from '@angular/router';
import { AdminAirDetails } from './admin/admin-air-details/admin-air-details';
import { AdminAirForm } from './admin/admin-air-form/admin-air-form';
import { AdminAirList } from './admin/admin-air-list/admin-air-list';
import { AdminAirTasks } from './admin/admin-air-tasks/admin-air-tasks';
import { AirAnalyses } from './user/air-analyses/air-analyses';

export const AIR_ADMIN_ROUTES: Routes = [
  { path: '', component: AdminAirList },
  { path: 'analyses', component: AirAnalyses },
  { path: 'taches', component: AdminAirTasks },
  { path: ':entity/nouveau', component: AdminAirForm },
  { path: ':entity/:id', component: AdminAirDetails },
  { path: ':entity/:id/modifier', component: AdminAirForm },
];
