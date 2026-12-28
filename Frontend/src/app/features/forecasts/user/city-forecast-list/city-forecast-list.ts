import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { Icon } from '../../../../shared/components/icon/icon';
import { sunAt } from '../../../../shared/components/sky/sun';
import { WeatherIcon } from '../../../../shared/components/weather-icon/weather-icon';
import { TypePrevision } from '../../models/forecast.models';
import { ConsensusCard } from '../consensus/consensus';
import { DaySky } from '../day-sky/day-sky';
import { ForecastsService } from '../../services/forecasts.service';

/** Page publique et utilisateur ; la ville favorite demande une connexion. */
@Component({
  selector: 'app-city-forecast-list',
  imports: [ConsensusCard, DatePipe, DaySky, DecimalPipe, Icon, RouterLink, WeatherIcon],
  templateUrl: './city-forecast-list.html',
  styleUrl: './city-forecast-list.css',
})
export class CityForecastList {
  protected readonly service = inject(ForecastsService);
  protected readonly auth = inject(AuthService);

  private readonly selected = signal<number | null>(null);
  protected readonly favourite = computed(() => this.service.favouriteCity(this.auth.userId()));
  protected readonly cityId = computed(
    () => this.selected() ?? this.favourite() ?? this.service.cities.all()[0]?.idCity ?? 0,
  );
  protected readonly hourly = computed(() => this.service.forecastsOf(this.cityId(), TypePrevision.HORAIRE));
  protected readonly daily = computed(() => this.service.forecastsOf(this.cityId(), TypePrevision.JOURNALIERE));

  protected select(idCity: number): void {
    this.selected.set(idCity);
  }

  protected isNight(date: string): boolean {
    const city = this.service.cities.find(this.cityId());
    return !!city && sunAt(new Date(date), city.latitude, city.longitude).elevation < -1;
  }

  protected setFavourite(): void {
    this.service.setFavouriteCity(this.auth.userId(), this.cityId());
  }
}
