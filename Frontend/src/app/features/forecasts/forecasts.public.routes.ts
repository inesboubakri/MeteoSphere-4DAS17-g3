import { Routes } from '@angular/router';
import { CityForecastList } from './user/city-forecast-list/city-forecast-list';

export const FORECASTS_PUBLIC_ROUTES: Routes = [
  { path: '', component: CityForecastList },
];
