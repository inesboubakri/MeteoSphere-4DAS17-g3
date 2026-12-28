import { Component, computed, inject, input } from '@angular/core';
import { Icon } from '../../../../shared/components/icon/icon';
import { AirService } from '../../services/air.service';

/** Bouton « M'alerter » d'une zone. */
@Component({
  selector: 'app-alert-toggle',
  imports: [Icon],
  templateUrl: './alert-toggle.html',
  styleUrl: './alert-toggle.css',
})
export class AlertToggle {
  protected readonly service = inject(AirService);
  readonly zoneId = input(0);
  protected readonly abonnement = computed(() => this.service.abonnement(this.zoneId()));
}
