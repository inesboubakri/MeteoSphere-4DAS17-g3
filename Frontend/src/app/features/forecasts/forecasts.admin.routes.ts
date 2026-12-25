import { Routes } from '@angular/router';
import { AdminForecastDetails } from './admin/admin-forecast-details/admin-forecast-details';
import { AdminForecastForm } from './admin/admin-forecast-form/admin-forecast-form';
import { AdminForecastList } from './admin/admin-forecast-list/admin-forecast-list';

export const FORECASTS_ADMIN_ROUTES: Routes = [
  { path: '', component: AdminForecastList },
  { path: ':entity/nouveau', component: AdminForecastForm },
  { path: ':entity/:id', component: AdminForecastDetails },
  { path: ':entity/:id/modifier', component: AdminForecastForm },
];
