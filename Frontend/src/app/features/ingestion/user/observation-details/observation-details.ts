import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Icon } from '../../../../shared/components/icon/icon';
import { Metric } from '../../../../shared/components/metric/metric';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { WeatherIcon } from '../../../../shared/components/weather-icon/weather-icon';
import { IngestionService } from '../../services/ingestion.service';
import { weatherOf } from '../../weather';

@Component({
  selector: 'app-observation-details',
  imports: [DatePipe, DecimalPipe, Icon, Metric, PageHeader, RouterLink, WeatherIcon],
  templateUrl: './observation-details.html',
  styleUrl: './observation-details.css',
})
export class ObservationDetails {
  private readonly service = inject(IngestionService);
  readonly id = input<string>();

  protected readonly observation = computed(() => {
    const item = this.service.observations.find(this.id());
    return item && { ...item, ...weatherOf(item.payload), zoneName: this.service.zoneName(item.zoneId) };
  });
}
