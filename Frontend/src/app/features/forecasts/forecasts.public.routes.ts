import { Routes } from '@angular/router';
import { authGuard } from '../../core/auth/auth.guard';
import { WeatherAssistant } from './user/weather-assistant/weather-assistant';
import { CityForecastList } from './user/city-forecast-list/city-forecast-list';

export const FORECASTS_PUBLIC_ROUTES: Routes = [
  { path: '', component: CityForecastList },
  { path: 'assistant', component: WeatherAssistant, canActivate: [authGuard] },
];
