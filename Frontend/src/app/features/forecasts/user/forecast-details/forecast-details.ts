import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Icon } from '../../../../shared/components/icon/icon';
import { Metric } from '../../../../shared/components/metric/metric';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { WeatherIcon } from '../../../../shared/components/weather-icon/weather-icon';
import { ConsensusCard } from '../consensus/consensus';
import { ForecastsService } from '../../services/forecasts.service';

@Component({
  selector: 'app-forecast-details',
  imports: [ConsensusCard, DatePipe, DecimalPipe, Icon, Metric, PageHeader, RouterLink, WeatherIcon],
  templateUrl: './forecast-details.html',
  styleUrl: './forecast-details.css',
})
export class ForecastDetails {
  protected readonly service = inject(ForecastsService);
  readonly id = input<string>();
  protected readonly forecast = computed(() => this.service.forecasts.find(this.id()));
}
