import { Routes } from '@angular/router';
import { StationDetails } from './user/station-details/station-details';
import { StationList } from './user/station-list/station-list';

export const STATIONS_USER_ROUTES: Routes = [
  { path: '', component: StationList },
  { path: ':id', component: StationDetails },
];
