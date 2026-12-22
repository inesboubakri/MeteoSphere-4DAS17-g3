import { Routes } from '@angular/router';
import { AdminStationDetails } from './admin/admin-station-details/admin-station-details';
import { AdminStationForm } from './admin/admin-station-form/admin-station-form';
import { AdminStationList } from './admin/admin-station-list/admin-station-list';

export const STATIONS_ADMIN_ROUTES: Routes = [
  { path: '', component: AdminStationList },
  { path: ':entity/nouveau', component: AdminStationForm },
  { path: ':entity/:id', component: AdminStationDetails },
  { path: ':entity/:id/modifier', component: AdminStationForm },
];
