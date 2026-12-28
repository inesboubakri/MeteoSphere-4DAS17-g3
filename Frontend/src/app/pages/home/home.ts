import { DecimalPipe, LowerCasePipe } from '@angular/common';
import { Component, computed, inject, linkedSignal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { ForecastsService } from '../../features/forecasts/services/forecasts.service';
import { DaySky } from '../../features/forecasts/user/day-sky/day-sky';
import { RefugesService } from '../../features/refuges/services/refuges.service';
import { ReportsService } from '../../features/reports/services/reports.service';
import { StationsService } from '../../features/stations/services/stations.service';
import { TripsService } from '../../features/trips/services/trips.service';
import { Landscape } from '../../features/trips/user/landscape/landscape';
import { Icon } from '../../shared/components/icon/icon';
import { zoneName } from '../../shared/data/zones';
import { LabelPipe } from '../../shared/pipes/label.pipe';

/** Accueil : le ciel en direct, puis ce qui se passe en Tunisie d'après les microservices. */
@Component({
  selector: 'app-home',
  imports: [DaySky, DecimalPipe, Icon, LabelPipe, Landscape, LowerCasePipe, RouterLink],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home {
  protected readonly auth = inject(AuthService);
  private readonly forecasts = inject(ForecastsService);
  private readonly reports = inject(ReportsService);
  private readonly refuges = inject(RefugesService);
  private readonly stationsService = inject(StationsService);
  private readonly trips = inject(TripsService);
  protected readonly zoneName = zoneName;

  /** Tunis à l'ouverture, puis la ville choisie. */
  protected readonly cityId = linkedSignal(() => {
    const cities = this.forecasts.cities.all();
    return (cities.find((city) => city.nom === 'Tunis') ?? cities[0])?.idCity ?? 0;
  });

  /** Sans réponse du service, l'accueil n'annonce ni zéro ni « aucune vigilance ». */
  protected readonly vigilanceLoaded = this.reports.vigilance.loaded;

  /** Zones de vigilance, la plus grave d'abord. */
  protected readonly vigilance = computed(() => [...this.reports.vigilance.all()].sort((a, b) => b.indice - a.indice));

  protected readonly shelters = computed(() => {
    const open = this.refuges.shelters.all().filter((s) => s.ouvert);
    const sum = (read: (s: (typeof open)[number]) => number) => open.reduce((total, s) => total + read(s), 0);
    return { loaded: this.refuges.shelters.loaded(), open: open.length, free: sum((s) => s.placesLibres), capacity: sum((s) => s.capacite) };
  });

  protected readonly stations = this.stationsService.stations;
  protected readonly online = computed(() => this.stations.all().filter((s) => s.statut === 'EN_LIGNE').length);

  /** La meilleure destination de chaque type (plage, désert, montagne, ville), avec son meilleur mois. */
  protected readonly destinations = computed(() =>
    this.trips.destinations.all()
      .map((destination) => ({
        destination,
        best: this.trips.climates.all().filter((c) => c.idDestination === destination.idDestination)
          .reduce<{ mois: number; temperatureMoyenne: number; scoreSaison: number } | undefined>((top, c) => (top && top.scoreSaison >= c.scoreSaison ? top : c), undefined),
      }))
      .sort((a, b) => (b.best?.scoreSaison ?? 0) - (a.best?.scoreSaison ?? 0))
      .filter((entry, i, all) => all.findIndex((other) => other.destination.type === entry.destination.type) === i),
  );

  protected monthName(mois: number): string {
    return new Date(2000, mois - 1).toLocaleDateString('fr-FR', { month: 'long' });
  }
}
