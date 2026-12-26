import { Component, effect, inject, input, signal } from '@angular/core';
import { Consensus } from '../../models/forecast.models';
import { ForecastsService } from '../../services/forecasts.service';

/** Explique une température : avis de chaque modèle, poids de chacun et écart entre eux. */
@Component({
  selector: 'app-consensus',
  templateUrl: './consensus.html',
  styleUrl: './consensus.css',
})
export class ConsensusCard {
  private readonly service = inject(ForecastsService);
  readonly idForecast = input.required<number>();
  protected readonly consensus = signal<Consensus | null>(null);

  constructor() {
    effect((onCleanup) => {
      const request = this.service.consensus(this.idForecast())
        .subscribe({ next: (value) => this.consensus.set(value), error: () => this.consensus.set(null) });
      onCleanup(() => request.unsubscribe());
    });
  }
}
