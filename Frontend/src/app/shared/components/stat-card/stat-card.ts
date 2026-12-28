import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Icon } from '../icon/icon';

@Component({
  selector: 'app-stat-card',
  imports: [Icon, RouterLink],
  templateUrl: './stat-card.html',
  styleUrl: './stat-card.css',
  host: { '[class]': 'tone()' },
})
export class StatCard {
  readonly label = input('');
  readonly value = input<number | string>(0);
  readonly icon = input('cloud');
  readonly link = input('.');
  /** Onglet à ouvrir dans la page. */
  readonly tab = input<string>();
  /** Couleur du pictogramme : orange, red, green, purple ; bleu sinon. */
  readonly tone = input('');
}
