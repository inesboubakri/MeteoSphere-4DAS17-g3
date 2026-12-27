import { Component, inject } from '@angular/core';
import { NavigationStart, Router, RouterOutlet } from '@angular/router';
import { ErrorService } from './core/http/error.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly errors = inject(ErrorService);

  constructor() {
    // Le message d'une page ne doit pas rester affiché sur la suivante
    inject(Router).events.subscribe((event) => {
      if (event instanceof NavigationStart) this.errors.clear();
    });
  }
}
