import { Component, inject } from '@angular/core';
import { AdminForm } from '../../../../shared/components/admin-form/admin-form';
import { ForecastsService } from '../../services/forecasts.service';
import { forecastsTables } from '../forecasts.tables';

@Component({
  selector: 'app-admin-forecast-form',
  imports: [AdminForm],
  templateUrl: './admin-forecast-form.html',
  styleUrl: './admin-forecast-form.css',
})
export class AdminForecastForm {
  protected readonly tables = forecastsTables(inject(ForecastsService));
}
