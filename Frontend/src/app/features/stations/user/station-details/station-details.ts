import { DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { StationsService } from '../../services/stations.service';

@Component({
  selector: 'app-station-details',
  imports: [DatePipe, LabelPipe, PageHeader, RouterLink, StatusBadge],
  templateUrl: './station-details.html',
  styleUrl: './station-details.css',
})
export class StationDetails {
  private readonly service = inject(StationsService);
  readonly id = input<string>();
  protected readonly station = computed(() => this.service.stations.find(this.id()));
  protected readonly sensors = computed(() =>
    this.service.sensorsOf(this.id() ?? '').map((sensor) => ({ sensor, readings: this.service.measurementsOf(sensor.idSensor) })),
  );
}
