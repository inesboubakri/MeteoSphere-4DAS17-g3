import { Component, computed, inject, input } from '@angular/core';
import { AirService } from '../../services/air.service';

/** Bouton « M'alerter » d'une zone. */
@Component({
  selector: 'app-alert-toggle',
  templateUrl: './alert-toggle.html',
  styleUrl: './alert-toggle.css',
})
export class AlertToggle {
  protected readonly service = inject(AirService);
  readonly zoneId = input(0);
  protected readonly abonnement = computed(() => this.service.abonnement(this.zoneId()));
}
