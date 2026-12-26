import { Component, computed, inject } from '@angular/core';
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
  private readonly service = inject(ForecastsService);
  // Recalculé quand les données arrivent, sinon les listes déroulantes restent vides après un rafraîchissement.
  protected readonly tables = computed(() => forecastsTables(this.service));
}
