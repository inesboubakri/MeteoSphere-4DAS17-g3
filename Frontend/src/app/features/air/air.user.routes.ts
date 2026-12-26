import { Routes } from '@angular/router';
import { AirAnalyses } from './user/air-analyses/air-analyses';
import { AirAssistant } from './user/air-assistant/air-assistant';
import { AirQuality } from './user/air-quality/air-quality';
import { HealthProfileForm } from './user/health-profile-form/health-profile-form';
import { ZoneDetails } from './user/zone-details/zone-details';

export const AIR_USER_ROUTES: Routes = [
  { path: '', component: AirQuality },
  { path: 'profil-sante', component: HealthProfileForm },
  { path: 'analyses', component: AirAnalyses },
  { path: 'assistant', component: AirAssistant },
  { path: ':id', component: ZoneDetails },
];
