import { Component, inject } from '@angular/core';
import { AdminDetails } from '../../../../shared/components/admin-details/admin-details';
import { ForecastsService } from '../../services/forecasts.service';
import { forecastsTables } from '../forecasts.tables';

@Component({
  selector: 'app-admin-forecast-details',
  imports: [AdminDetails],
  templateUrl: './admin-forecast-details.html',
  styleUrl: './admin-forecast-details.css',
})
export class AdminForecastDetails {
  protected readonly tables = forecastsTables(inject(ForecastsService));
}
