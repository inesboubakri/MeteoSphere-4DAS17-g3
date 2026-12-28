import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MenuItem } from '../../../core/navigation/menu.config';

@Component({
  selector: 'app-footer',
  imports: [RouterLink],
  templateUrl: './footer.html',
  styleUrl: './footer.css',
})
export class Footer {
  readonly items = input<MenuItem[]>([]);
  protected readonly year = new Date().getFullYear();
}
