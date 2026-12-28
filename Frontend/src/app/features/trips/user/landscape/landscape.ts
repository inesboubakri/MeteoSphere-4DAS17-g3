import { Component, input } from '@angular/core';

/** Petit paysage dessiné selon le type de destination : ville, plage, désert ou montagne. */
@Component({
  selector: 'app-landscape',
  templateUrl: './landscape.html',
  styleUrl: './landscape.css',
})
export class Landscape {
  readonly type = input<string>('VILLE');
  /** 0, 1 ou 2 : même paysage, autre côté et autre lumière. */
  readonly variant = input(0);
}
