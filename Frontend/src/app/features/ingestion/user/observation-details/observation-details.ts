
import { Component, computed, inject, input } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { IngestionService } from '../../services/ingestion.service';

@Component({
  selector: 'app-observation-details',
  imports: [DatePipe, DecimalPipe, PageHeader, RouterLink],
  templateUrl: './observation-details.html',
  styleUrl: './observation-details.css',
})
export class ObservationDetails {
  private readonly service = inject(IngestionService);

  readonly id = input<string>();

  constructor() {
    this.service.loadLatestObservations();
  }

  protected readonly observation = computed(() => {
    const item = this.service.observations.find(this.id());

    if (!item) return null;

    let data: any = {};

    try {
      data = JSON.parse(item.payload || '{}');
    } catch {
      data = {};
    }

    const current = data.current ?? {};
    const main = data.main ?? {};
    const weather = data.weather?.[0] ?? {};
    const isOpenMeteo = !!data.current;

    const numberOrNull = (value: unknown): number | null => {
      if (value === null || value === undefined || value === '') return null;
      const n = Number(value);
      return Number.isFinite(n) ? n : null;
    };

    const temperature = numberOrNull(
      current.temperature_2m ?? main.temp
    );

    const feelsLike = numberOrNull(
      current.apparent_temperature ?? main.feels_like
    );

    const humidity = numberOrNull(
      current.relative_humidity_2m ?? main.humidity
    );

    const windSpeed = numberOrNull(
      isOpenMeteo
        ? current.wind_speed_10m
        : data.wind?.speed != null
          ? Number(data.wind.speed) * 3.6
          : null
    );

    const precipitation = numberOrNull(
      current.precipitation ??
      data.rain?.['1h'] ??
      data.snow?.['1h']
    );

    const code = Number(current.weather_code);

    let description = weather.description ?? 'Conditions météo';

    if (isOpenMeteo) {
      if (code === 0) description = 'Ciel dégagé';
      else if (code === 1) description = 'Principalement dégagé';
      else if (code === 2) description = 'Partiellement nuageux';
      else if (code === 3) description = 'Couvert';
      else if (code === 45 || code === 48) description = 'Brouillard';
      else if (code >= 51 && code <= 67) description = 'Pluie';
      else if (code >= 71 && code <= 77) description = 'Neige';
      else if (code >= 80 && code <= 82) description = 'Averses';
      else if (code >= 95) description = 'Orage';
      else description = 'Conditions météo';
    }

    const text = String(description).toLowerCase();

    const weatherIcon = text.includes('orage') ? '⛈️'
      : text.includes('pluie') || text.includes('averse') ? '🌧️'
      : text.includes('neige') ? '❄️'
      : text.includes('brouillard') ? '🌫️'
      : text.includes('nuage') ? '🌤️'
      : text.includes('couvert') ? '☁️'
      : '☀️';

    return {
      ...item,
      zoneName: this.service.zoneName(item.zoneId),
      temperature,
      feelsLike,
      humidity,
      windSpeed,
      precipitation,
      description,
      weatherIcon,
      pressure: numberOrNull(main.pressure),
      visibility: numberOrNull(data.visibility),
      windDirection: current.wind_direction_10m ?? data.wind?.deg ?? null,
      source: isOpenMeteo ? 'Open-Meteo' : 'OpenWeather',
    };
  });
}

