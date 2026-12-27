import { Routes } from '@angular/router';
import { AdminTripDetails } from './admin/admin-trip-details/admin-trip-details';
import { AdminTripForm } from './admin/admin-trip-form/admin-trip-form';
import { AdminTripList } from './admin/admin-trip-list/admin-trip-list';

export const TRIPS_ADMIN_ROUTES: Routes = [
  { path: '', component: AdminTripList },
  { path: ':entity/nouveau', component: AdminTripForm },
  { path: ':entity/:id', component: AdminTripDetails },
  { path: ':entity/:id/modifier', component: AdminTripForm },
];
