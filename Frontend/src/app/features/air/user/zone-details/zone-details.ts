import { DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { AirService } from '../../services/air.service';

@Component({
  selector: 'app-zone-details',
  imports: [DatePipe, LabelPipe, PageHeader, RouterLink, StatusBadge],
  templateUrl: './zone-details.html',
  styleUrl: './zone-details.css',
})
export class ZoneDetails {
  protected readonly service = inject(AirService);
  readonly id = input<string>();
  protected readonly zone = computed(() => this.service.zones.find(this.id()));
  protected readonly readings = computed(() => this.service.readings.all().filter((r) => r.idZone === this.zone()?.idZone));
  protected readonly sources = computed(() => this.service.sources.all().filter((s) => s.idZone === this.zone()?.idZone));
}
