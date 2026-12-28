import { DecimalPipe } from '@angular/common';
import { ApplicationRef, Component, computed, effect, inject, signal } from '@angular/core';
import { MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { DestinationClimate } from '../../models/trip.models';
import { TripsService } from '../../services/trips.service';
import { Landscape } from '../landscape/landscape';

const SEASONS = [
  { label: 'Toute l’année', months: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12] },
  { label: 'Hiver', months: [12, 1, 2] },
  { label: 'Printemps', months: [3, 4, 5] },
  { label: 'Été', months: [6, 7, 8] },
  { label: 'Automne', months: [9, 10, 11] },
];

/** Galerie des destinations, classées selon la saison choisie. */
@Component({
  selector: 'app-destination-list',
  imports: [DecimalPipe, LabelPipe, Landscape, MapView, PageHeader],
  templateUrl: './destination-list.html',
  styleUrl: './destination-list.css',
})
export class DestinationList {
  protected readonly service = inject(TripsService);
  private readonly app = inject(ApplicationRef);
  protected readonly seasons = SEASONS;
  protected readonly season = signal(SEASONS[0]);

  /** Meilleur mois de chaque destination, choisi par le backend (idDestination → climat). */
  private readonly best = signal<Record<string, DestinationClimate | undefined>>({});

  protected readonly cards = computed(() =>
    this.service.destinations.all()
      .map((destination, i) => {
        const climates = this.service.climates.all().filter((c) => c.idDestination === destination.idDestination).sort((a, b) => a.mois - b.mois);
        const inSeason = climates.filter((c) => this.season().months.includes(c.mois)).sort((a, b) => b.scoreSaison - a.scoreSaison);
        const top = (this.season() === SEASONS[0] ? this.best()[destination.idDestination] : undefined) ?? inSeason.at(0);
        return { destination, climates, top, variant: i };
      })
      .sort((a, b) => (b.top?.scoreSaison ?? 0) - (a.top?.scoreSaison ?? 0)),
  );

  protected readonly markers = computed(() =>
    this.service.destinations.all().map((d) => ({ latitude: d.latitude, longitude: d.longitude, label: d.description, text: d.nom })),
  );

  constructor() {
    effect(() => {
      for (const { idDestination } of this.service.destinations.all()) {
        this.service.bestPeriod(idDestination).subscribe({
          next: ([first]) => this.best.update((all) => ({ ...all, [idDestination]: first })),
          error: () => undefined,
        });
      }
    });
  }

  /** Les cartes glissent vers leur nouvelle place, si le navigateur sait le faire. */
  protected choose(season: (typeof SEASONS)[number]): void {
    const update = () => {
      this.season.set(season);
      this.app.tick();
    };
    if (document.startViewTransition) document.startViewTransition(update);
    else update();
  }

  protected monthName(mois: number, month: 'long' | 'short' = 'long'): string {
    return new Date(2000, mois - 1).toLocaleDateString('fr-FR', { month });
  }
}
