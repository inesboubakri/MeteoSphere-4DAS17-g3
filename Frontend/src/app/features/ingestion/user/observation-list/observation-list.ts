import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Icon } from '../../../../shared/components/icon/icon';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { WeatherIcon } from '../../../../shared/components/weather-icon/weather-icon';
import { IngestionService } from '../../services/ingestion.service';
import { weatherOf } from '../../weather';

@Component({
  selector: 'app-observation-list',
  imports: [DatePipe, DecimalPipe, Icon, PageHeader, RouterLink, WeatherIcon],
  templateUrl: './observation-list.html',
  styleUrl: './observation-list.css',
})
export class ObservationList {
  protected readonly service = inject(IngestionService);

  /** Dernière observation de chaque zone. */
  protected readonly latest = computed(() => {
    const newestFirst = [...this.service.observations.all()].sort((a, b) => b.dateReception.localeCompare(a.dateReception));
    return newestFirst
      .filter((o, i) => newestFirst.findIndex((other) => other.zoneId === o.zoneId) === i)
      .map((o) => ({ ...o, ...weatherOf(o.payload) }));
  });

  constructor() {
    // Relire à chaque visite, puis chaque minute : une collecte automatique a pu arriver
    this.service.loadObservations();
    const timer = setInterval(() => this.service.loadObservations(), 60_000);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }
}
