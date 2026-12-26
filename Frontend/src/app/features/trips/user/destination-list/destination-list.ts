import { Component, computed, effect, inject, signal } from '@angular/core';
import { MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { DestinationClimate } from '../../models/trip.models';
import { TripsService } from '../../services/trips.service';

@Component({
  selector: 'app-destination-list',
  imports: [LabelPipe, MapView, PageHeader],
  templateUrl: './destination-list.html',
  styleUrl: './destination-list.css',
})
export class DestinationList {
  protected readonly service = inject(TripsService);

  protected readonly cards = computed(() =>
    this.service.destinations.all().map((destination) => ({
      destination,
      climates: this.service.climates.all().filter((c) => c.idDestination === destination.idDestination),
    })),
  );

  /** Meilleur mois de chaque destination, choisi par le backend (idDestination → climat). */
  protected readonly best = signal<Record<string, DestinationClimate | undefined>>({});

  protected readonly markers = computed(() =>
    this.service.destinations.all().map((d) => ({ latitude: d.latitude, longitude: d.longitude, label: d.nom, text: d.nom })),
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

  protected monthName(mois: number): string {
    return new Date(2000, mois - 1).toLocaleDateString('fr-FR', { month: 'long' });
  }
}
