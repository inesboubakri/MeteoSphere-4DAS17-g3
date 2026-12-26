import { Component, inject } from '@angular/core';
import { AdminList } from '../../../../shared/components/admin-list/admin-list';
import { ForecastsService } from '../../services/forecasts.service';
import { forecastsTables } from '../forecasts.tables';

@Component({
  selector: 'app-admin-forecast-list',
  imports: [AdminList],
  templateUrl: './admin-forecast-list.html',
  styleUrl: './admin-forecast-list.css',
})
export class AdminForecastList {
  protected readonly service = inject(ForecastsService);
  protected readonly tables = forecastsTables(this.service);
}
