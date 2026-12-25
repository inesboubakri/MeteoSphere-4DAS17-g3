import { Routes } from '@angular/router';
import { RequestDetails } from './user/request-details/request-details';
import { RequestForm } from './user/request-form/request-form';
import { RequestList } from './user/request-list/request-list';
import { ShelterMap } from './user/shelter-map/shelter-map';

export const REFUGES_USER_ROUTES: Routes = [
  { path: '', component: RequestList },
  { path: 'carte', component: ShelterMap },
  { path: 'nouveau', component: RequestForm },
  { path: ':id', component: RequestDetails },
  { path: ':id/modifier', component: RequestForm },
];
