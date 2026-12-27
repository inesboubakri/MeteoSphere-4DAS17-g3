import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PUBLIC_MENU } from '../../core/navigation/menu.config';
import { Icon } from '../../shared/components/icon/icon';

@Component({
  selector: 'app-home',
  imports: [Icon, RouterLink],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home {
  protected readonly pages = PUBLIC_MENU.filter((item) => item.path !== '/');
}
