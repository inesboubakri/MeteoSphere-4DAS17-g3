import { Routes } from '@angular/router';
import { authGuard } from '../../core/auth/auth.guard';
import { AirAnalyses } from './user/air-analyses/air-analyses';
import { AirAssistant } from './user/air-assistant/air-assistant';
import { AirQuality } from './user/air-quality/air-quality';
import { ZoneDetails } from './user/zone-details/zone-details';

export const AIR_PUBLIC_ROUTES: Routes = [
  { path: '', component: AirQuality },
  { path: 'analyses', component: AirAnalyses, canActivate: [authGuard] },
  { path: 'assistant', component: AirAssistant, canActivate: [authGuard] },
  { path: ':id', component: ZoneDetails, canActivate: [authGuard] },
];
