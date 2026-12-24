import { DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, filter, of, switchMap } from 'rxjs';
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
  private readonly zoneId = toObservable(this.id).pipe(filter((id) => id !== undefined));
  protected readonly vent = toSignal(this.zoneId.pipe(switchMap((id) => this.service.vent(id).pipe(catchError(() => of(undefined))))));
  protected readonly conseils = toSignal(this.zoneId.pipe(switchMap((id) => this.service.conseils(id).pipe(catchError(() => of([]))))));
  protected readonly zone = computed(() => this.service.zones.find(this.id()));
  protected readonly readings = computed(() => this.service.readings.all().filter((r) => r.zoneId === this.zone()?.id));
  protected readonly sources = computed(() => this.service.sources.all().filter((s) => s.zoneId === this.zone()?.id));
}
