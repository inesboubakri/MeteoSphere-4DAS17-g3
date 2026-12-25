import { Routes } from '@angular/router';
import { CityForecastList } from './user/city-forecast-list/city-forecast-list';
import { ForecastDetails } from './user/forecast-details/forecast-details';

export const FORECASTS_USER_ROUTES: Routes = [
  { path: '', component: CityForecastList },
  { path: ':id', component: ForecastDetails },
];
