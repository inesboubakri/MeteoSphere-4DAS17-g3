import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { TypePrevision } from '../../models/forecast.models';
import { ConsensusCard } from '../consensus/consensus';
import { ForecastsService } from '../../services/forecasts.service';

/** Page publique et utilisateur ; la ville favorite demande une connexion. */
@Component({
  selector: 'app-city-forecast-list',
  imports: [ConsensusCard, DatePipe, PageHeader, RouterLink],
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

  protected setFavourite(): void {
    this.service.setFavouriteCity(this.auth.userId(), this.cityId());
  }
}
