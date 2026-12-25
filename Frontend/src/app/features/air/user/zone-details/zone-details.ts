import { DatePipe } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, filter, of, switchMap } from 'rxjs';
import { AuthService } from '../../../../core/auth/auth.service';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { PollutionSource } from '../../models/air.models';
import { AirService } from '../../services/air.service';

@Component({
  selector: 'app-zone-details',
  imports: [DatePipe, LabelPipe, PageHeader, RouterLink, StatusBadge],
  templateUrl: './zone-details.html',
  styleUrl: './zone-details.css',
})
export class ZoneDetails {
  protected readonly service = inject(AirService);
  protected readonly auth = inject(AuthService);
  readonly id = input<string>();
  private readonly zoneId = toObservable(this.id).pipe(filter((id) => id !== undefined));
  protected readonly vent = toSignal(this.zoneId.pipe(switchMap((id) => this.service.vent(id).pipe(catchError(() => of(undefined))))));
  protected readonly latest = toSignal(this.zoneId.pipe(switchMap((id) => this.service.derniersReleves(id).pipe(catchError(() => of([]))))));
  /** Un visiteur n'a pas de profil santé : pas de conseils personnalisés. */
  protected readonly conseils = toSignal(
    this.zoneId.pipe(switchMap((id) => (this.auth.isLoggedIn() ? this.service.conseils(id).pipe(catchError(() => of([]))) : of([])))),
  );
  protected readonly zone = computed(() => this.service.zones.find(this.id()));
  /** Du plus récent au plus ancien. */
  protected readonly readings = computed(() =>
    this.service.readings.all()
      .filter((r) => r.zoneId === this.zone()?.id)
      .sort((a, b) => b.dateMesure.localeCompare(a.dateMesure)),
  );
  protected readonly sources = computed(() => this.service.sources.all().filter((s) => s.zoneId === this.zone()?.id));

  protected pollutants(source: PollutionSource): string {
    return source.pollutantIds.map((id) => this.service.pollutantName(id)).join(', ');
  }
}
