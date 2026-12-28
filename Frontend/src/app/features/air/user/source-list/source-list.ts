import { Component, inject, input } from '@angular/core';
import { Icon } from '../../../../shared/components/icon/icon';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { ICONES_SOURCE, SourceAffichee } from '../../models/air.models';
import { AirService } from '../../services/air.service';

/** Sources de pollution, avec un badge « Confirmée » quand l'administrateur les a validées. */
@Component({
  selector: 'app-source-list',
  imports: [Icon, LabelPipe],
  templateUrl: './source-list.html',
  styleUrl: './source-list.css',
})
export class SourceList {
  private readonly service = inject(AirService);
  readonly sources = input<SourceAffichee[]>([]);
  /** État de la recherche sur la carte. */
  readonly etat = input<'en cours' | 'erreur' | 'faite'>('faite');
  protected readonly icones = ICONES_SOURCE;

  protected polluants(source: SourceAffichee): string {
    return source.pollutantIds.map((id) => this.service.pollutantName(id)).join(', ');
  }
}
