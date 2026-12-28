import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, effect, inject, input, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Icon } from '../../../../shared/components/icon/icon';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { zoneName } from '../../../../shared/data/zones';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { CAPTEUR_ICONS, Measurement, TypeCapteur } from '../../models/station.models';
import { StationsService } from '../../services/stations.service';

@Component({
  selector: 'app-station-details',
  imports: [DatePipe, DecimalPipe, Icon, LabelPipe, PageHeader, RouterLink, StatusBadge],
  templateUrl: './station-details.html',
  styleUrl: './station-details.css',
})
export class StationDetails {
  private readonly service = inject(StationsService);
  readonly id = input<string>();
  protected readonly station = computed(() => this.service.stations.find(this.id()));
  protected readonly zoneName = zoneName;
  protected readonly sensors = computed(() =>
    this.service.sensorsOf(this.id() ?? '').map((sensor) => {
      const readings = this.service.measurementsOf(sensor.idSensor);
      return {
        sensor, readings: readings.slice(0, 4), line: this.sparkline(readings.slice(0, 48)),
        stats: this.service.stats().find((s) => s.idSensor === sensor.idSensor && s.nombre > 0),
      };
    }),
  );

  constructor() {
    const read = () => {
      const id = this.id();
      if (id) this.service.loadStation(id);
    };
    effect(() => {
      this.id(); // l'identifiant arrive de l'adresse après le constructeur
      untracked(read);
    });
    this.service.watch(read);
  }

  /** Petite courbe des dernières mesures, de la plus ancienne à la plus récente, dans un dessin de 100 × 30. */
  private sparkline(readings: Measurement[]): string {
    const values = readings.map((r) => r.valeur).reverse();
    if (values.length < 2) return '';
    const [min, max] = [Math.min(...values), Math.max(...values)];
    return values.map((v, i) => `${(100 * i / (values.length - 1)).toFixed(1)},${(27 - ((v - min) / (max - min || 1)) * 24).toFixed(1)}`).join(' ');
  }

  protected icon(type: TypeCapteur): string {
    return CAPTEUR_ICONS[type] ?? 'gauge';
  }
}
