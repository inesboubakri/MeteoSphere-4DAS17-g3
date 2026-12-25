import { Routes } from '@angular/router';
import { AdminAirDetails } from './admin/admin-air-details/admin-air-details';
import { AdminAirForm } from './admin/admin-air-form/admin-air-form';
import { AdminAirList } from './admin/admin-air-list/admin-air-list';

export const AIR_ADMIN_ROUTES: Routes = [
  { path: '', component: AdminAirList },
  { path: ':entity/nouveau', component: AdminAirForm },
  { path: ':entity/:id', component: AdminAirDetails },
  { path: ':entity/:id/modifier', component: AdminAirForm },
];
