import { Routes } from '@angular/router';
import { ObservationDetails } from './user/observation-details/observation-details';
import { ObservationList } from './user/observation-list/observation-list';

export const INGESTION_USER_ROUTES: Routes = [
  { path: '', component: ObservationList },
  { path: ':id', component: ObservationDetails },
];
