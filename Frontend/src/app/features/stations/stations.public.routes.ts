import { Routes } from '@angular/router';
import { StationList } from './user/station-list/station-list';

export const STATIONS_PUBLIC_ROUTES: Routes = [
  { path: '', component: StationList },
];
