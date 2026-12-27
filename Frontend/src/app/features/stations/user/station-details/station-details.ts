import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, effect, inject, input, untracked } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { zoneName } from '../../../../shared/data/zones';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { StationsService } from '../../services/stations.service';

@Component({
  selector: 'app-station-details',
  imports: [DatePipe, DecimalPipe, LabelPipe, PageHeader, RouterLink, StatusBadge],
  templateUrl: './station-details.html',
  styleUrl: './station-details.css',
})
export class StationDetails {
  private readonly service = inject(StationsService);
  readonly id = input<string>();
  protected readonly station = computed(() => this.service.stations.find(this.id()));
  protected readonly zoneName = zoneName;
  protected readonly sensors = computed(() =>
    this.service.sensorsOf(this.id() ?? '').map((sensor) => ({
      sensor,
      readings: this.service.measurementsOf(sensor.idSensor).slice(0, 5),
      stats: this.service.stats().find((s) => s.idSensor === sensor.idSensor && s.nombre > 0),
    })),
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
}
