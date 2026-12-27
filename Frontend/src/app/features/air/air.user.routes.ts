import { Routes } from '@angular/router';
import { AirQuality } from './user/air-quality/air-quality';
import { HealthProfileForm } from './user/health-profile-form/health-profile-form';
import { ZoneDetails } from './user/zone-details/zone-details';

export const AIR_USER_ROUTES: Routes = [
  { path: '', component: AirQuality },
  { path: 'profil-sante', component: HealthProfileForm },
  { path: ':id', component: ZoneDetails },
];
