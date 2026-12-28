import { Component, input } from '@angular/core';
import { Icon } from '../icon/icon';

/** Une mesure : icône, libellé et valeur. Sans valeur, un tiret s'affiche. */
@Component({
  selector: 'app-metric',
  imports: [Icon],
  templateUrl: './metric.html',
  styleUrl: './metric.css',
})
export class Metric {
  readonly icon = input('gauge');
  readonly label = input('');
  readonly value = input<string | number | null | undefined>('');
  readonly unit = input('');
}
