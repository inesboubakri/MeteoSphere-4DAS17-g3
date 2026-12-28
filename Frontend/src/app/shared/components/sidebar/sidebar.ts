import { Component, input, output } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { MenuItem } from '../../../core/navigation/menu.config';
import { Icon } from '../icon/icon';

@Component({
  selector: 'app-sidebar',
  imports: [Icon, RouterLink, RouterLinkActive],
  templateUrl: './sidebar.html',
  styleUrl: './sidebar.css',
})
export class Sidebar {
  readonly items = input<MenuItem[]>([]);
  /** Sur petit écran : affichée ou cachée. */
  readonly open = input(false);
  /** Couleurs de nuit, pour l'administration. */
  readonly night = input(false);
  readonly navigated = output<void>();
  readonly loggedOut = output<void>();
}
