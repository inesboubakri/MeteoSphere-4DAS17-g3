import { Component, ElementRef, effect, inject, viewChild } from '@angular/core';
import { NavigationStart, Router, RouterOutlet } from '@angular/router';
import { ErrorService } from './core/http/error.service';
import { Icon } from './shared/components/icon/icon';

@Component({
  selector: 'app-root',
  imports: [Icon, RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {
  protected readonly errors = inject(ErrorService);
  private readonly toast = viewChild<ElementRef<HTMLElement>>('toast');

  constructor() {
    // Le message d'une page ne doit pas rester affiché sur la suivante
    inject(Router).events.subscribe((event) => {
      if (event instanceof NavigationStart) this.errors.clear();
    });
    // « popover » : le message reste visible même au-dessus d'une fenêtre ouverte
    effect(() => this.toast()?.nativeElement.showPopover?.());
  }
}
