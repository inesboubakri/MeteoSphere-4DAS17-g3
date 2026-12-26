import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { InfoCard } from '../../../../shared/components/info-card/info-card';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { Column } from '../../../../shared/models/table-config';
import { ConsensusCard } from '../consensus/consensus';
import { ForecastsService } from '../../services/forecasts.service';

@Component({
  selector: 'app-forecast-details',
  imports: [ConsensusCard, InfoCard, PageHeader, RouterLink],
  templateUrl: './forecast-details.html',
  styleUrl: './forecast-details.css',
})
export class ForecastDetails {
  private readonly service = inject(ForecastsService);
  readonly id = input<string>();
  protected readonly forecast = computed(() => this.service.forecasts.find(this.id()));
  protected readonly columns: Column[] = [
    { key: 'idCity', label: 'Ville', value: (r) => this.service.cityName(r['idCity']) },
    { key: 'dateCible', label: 'Date', type: 'datetime' },
    { key: 'temperature', label: 'Température prévue (°C)' },
    { key: 'temperatureCorrigee', label: 'Température corrigée (°C)' },
    { key: 'humidite', label: 'Humidité (%)' },
    { key: 'vitesseVent', label: 'Vent (km/h)' },
    { key: 'pression', label: 'Pression (hPa)' },
    { key: 'precipitation', label: 'Précipitations (mm)' },
    { key: 'visibilite', label: 'Visibilité (km)' },
  ];
}
