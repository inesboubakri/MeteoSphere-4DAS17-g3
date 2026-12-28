import { DecimalPipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { Icon } from '../../../../shared/components/icon/icon';
import { Consensus } from '../../models/forecast.models';
import { ForecastsService } from '../../services/forecasts.service';

/** Explique une température : avis de chaque modèle, poids de chacun et écart entre eux. */
@Component({
  selector: 'app-consensus',
  imports: [DecimalPipe, Icon],
  templateUrl: './consensus.html',
  styleUrl: './consensus.css',
})
export class ConsensusCard {
  private readonly service = inject(ForecastsService);
  readonly idForecast = input.required<number>();
  protected readonly consensus = signal<Consensus | null>(null);

  /** Place d'une température sur l'axe commun, en %. */
  protected readonly at = computed(() => {
    const values = this.consensus()?.modeles.map((m) => m.temperature) ?? [];
    const [min, max] = [Math.min(...values) - 0.5, Math.max(...values) + 0.5];
    return (temperature: number) => (100 * (temperature - min)) / (max - min);
  });

  constructor() {
    effect((onCleanup) => {
      const request = this.service.consensus(this.idForecast())
        .subscribe({ next: (value) => this.consensus.set(value), error: () => this.consensus.set(null) });
      onCleanup(() => request.unsubscribe());
    });
  }
}
