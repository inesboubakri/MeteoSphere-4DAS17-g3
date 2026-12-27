import { Routes } from '@angular/router';
import { AdminRefugeDetails } from './admin/admin-refuge-details/admin-refuge-details';
import { AdminRefugeForm } from './admin/admin-refuge-form/admin-refuge-form';
import { AdminRefugeList } from './admin/admin-refuge-list/admin-refuge-list';

export const REFUGES_ADMIN_ROUTES: Routes = [
  { path: '', component: AdminRefugeList },
  { path: ':entity/nouveau', component: AdminRefugeForm },
  { path: ':entity/:id', component: AdminRefugeDetails },
  { path: ':entity/:id/modifier', component: AdminRefugeForm },
];
