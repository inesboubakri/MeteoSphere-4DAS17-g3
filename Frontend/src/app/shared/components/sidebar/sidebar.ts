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
  /** Ouverte (libellés visibles) ; sur petit écran, affichée ou cachée. */
  readonly open = input(false);
  readonly navigated = output<void>();
  readonly loggedOut = output<void>();
}
