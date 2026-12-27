import { Routes } from '@angular/router';
import { DestinationList } from './user/destination-list/destination-list';
import { TripDetails } from './user/trip-details/trip-details';
import { TripForm } from './user/trip-form/trip-form';
import { TripList } from './user/trip-list/trip-list';

export const TRIPS_USER_ROUTES: Routes = [
  { path: '', component: TripList },
  { path: 'destinations', component: DestinationList },
  { path: 'nouveau', component: TripForm },
  { path: ':id', component: TripDetails },
  { path: ':id/modifier', component: TripForm },
];
