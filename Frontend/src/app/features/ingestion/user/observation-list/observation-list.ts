
import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { IngestionService } from '../../services/ingestion.service';

@Component({
  selector: 'app-observation-list',
  imports: [DatePipe, DecimalPipe, PageHeader, RouterLink],
  templateUrl: './observation-list.html',
  styleUrl: './observation-list.css',
})
export class ObservationList {
  protected readonly service = inject(IngestionService);

  constructor() {
    this.service.loadLatestObservations();
  }

  /** Dernière observation de chaque zone, avec les données météo extraites. */
  protected readonly latest = computed(() => {
    const newestFirst = [...this.service.observations.all()]
      .sort((a, b) =>
        b.dateReception.localeCompare(a.dateReception)
      );

    const latestByZone = newestFirst.filter(
      (observation, index) =>
        newestFirst.findIndex(
          (other) => other.zoneId === observation.zoneId
        ) === index
    );

    return latestByZone.map((observation) => {
      const data = this.parsePayload(observation.payload);

      const current = data.current ?? {};
      const main = data.main ?? {};
      const weather = data.weather?.[0] ?? {};

      const isOpenMeteo = !!data.current;

      const temperature = this.toNumber(
        current.temperature_2m ?? main.temp
      );

      const feelsLike = this.toNumber(
        current.apparent_temperature ?? main.feels_like
      );

      const humidity = this.toNumber(
        current.relative_humidity_2m ?? main.humidity
      );

      let windSpeed = this.toNumber(
        current.wind_speed_10m
      );

      // OpenWeather fournit la vitesse en m/s.
      if (!isOpenMeteo && main && data.wind?.speed != null) {
        windSpeed = Number(data.wind.speed) * 3.6;
      }

      const precipitation = this.toNumber(
        current.precipitation ??
        data.rain?.['1h'] ??
        data.snow?.['1h']
      );

      const description = isOpenMeteo
        ? this.getOpenMeteoDescription(current.weather_code)
        : this.capitalize(weather.description ?? 'Conditions météo');

      return {
        ...observation,
        temperature,
        feelsLike,
        humidity,
        windSpeed,
        precipitation,
        description,
        weatherIcon: this.getWeatherIcon(description),
      };
    });
  });

  private parsePayload(payload: string): any {
    try {
      return JSON.parse(payload || '{}');
    } catch {
      return {};
    }
  }

  private toNumber(value: unknown): number | null {
    if (value === null || value === undefined || value === '') {
      return null;
    }

    const number = Number(value);
    return Number.isFinite(number) ? number : null;
  }

  private capitalize(value: string): string {
    return value.charAt(0).toUpperCase() + value.slice(1);
  }

  private getOpenMeteoDescription(code: number | undefined): string {
    if (code === 0) return 'Ciel dégagé';
    if (code === 1) return 'Principalement dégagé';
    if (code === 2) return 'Partiellement nuageux';
    if (code === 3) return 'Couvert';
    if (code === 45 || code === 48) return 'Brouillard';
    if (code !== undefined && code >= 51 && code <= 67) return 'Pluie';
    if (code !== undefined && code >= 71 && code <= 77) return 'Neige';
    if (code !== undefined && code >= 80 && code <= 82) return 'Averses';
    if (code !== undefined && code >= 85 && code <= 86) return 'Averses de neige';
    if (code !== undefined && code >= 95) return 'Orage';

    return 'Conditions météo';
  }

  private getWeatherIcon(description: string): string {
    const value = description.toLowerCase();

    if (value.includes('orage')) return '⛈️';
    if (value.includes('pluie') || value.includes('averse')) return '🌧️';
    if (value.includes('neige')) return '❄️';
    if (value.includes('brouillard')) return '🌫️';
    if (value.includes('couvert')) return '☁️';
    if (value.includes('nuage')) return '🌤️';

    return '☀️';
  }
}
