import { Component, input } from '@angular/core';
import { enumOptions } from '../../../../shared/models/table-config';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { COULEURS_INDICE, IndiceQualiteAir } from '../../models/air.models';

/** Les cinq niveaux de l'air, de « Bon » à « Dangereux » ; le niveau actuel ressort. */
@Component({
  selector: 'app-air-scale',
  imports: [LabelPipe],
  templateUrl: './air-scale.html',
  styleUrl: './air-scale.css',
})
export class AirScale {
  readonly level = input<IndiceQualiteAir | null | undefined>(undefined);
  protected readonly steps = enumOptions(IndiceQualiteAir).map(({ value }) => ({ value, color: COULEURS_INDICE[value as IndiceQualiteAir] }));
}
