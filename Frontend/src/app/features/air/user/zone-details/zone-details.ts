import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, filter, of, startWith, switchMap } from 'rxjs';
import { AuthService } from '../../../../core/auth/auth.service';
import { Icon } from '../../../../shared/components/icon/icon';
import { LineChart } from '../../../../shared/components/line-chart/line-chart';
import { MapMarker, MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { AirReading, COULEURS_INDICE, sourceMarker } from '../../models/air.models';
import { AirService } from '../../services/air.service';
import { AirScale } from '../air-scale/air-scale';
import { AlertToggle } from '../alert-toggle/alert-toggle';
import { SourceList } from '../source-list/source-list';
import { DailyAdvice } from '../daily-advice/daily-advice';
import { OfficialAdvice } from '../official-advice/official-advice';

@Component({
  selector: 'app-zone-details',
  imports: [AirScale, AlertToggle, DailyAdvice, DatePipe, DecimalPipe, Icon, LabelPipe, LineChart, MapView, OfficialAdvice, PageHeader, RouterLink, SourceList, StatusBadge],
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
  protected readonly zone = computed(() => this.service.zones.find(this.id()));
  /** Polluant de la courbe : celui choisi, sinon le plus proche de son seuil. */
  protected readonly choix = signal<number | undefined>(undefined);
  protected readonly polluant = computed(() => {
    const part = (r: AirReading) => r.concentration / (this.service.pollutants.find(r.pollutantId)?.seuilAlerte ?? Infinity);
    const pire = [...(this.latest() ?? [])].sort((a, b) => part(b) - part(a))[0];
    return this.service.pollutants.find(this.choix() ?? pire?.pollutantId);
  });
  protected readonly points = computed(() => {
    const zone = this.zone();
    const depuis = Date.now() - 7 * 86_400_000;
    return zone
      ? this.service.releves(zone.id)
        .filter((r) => r.pollutantId === this.polluant()?.id && new Date(r.dateMesure).getTime() >= depuis)
        .map((r) => ({ date: r.dateMesure, value: r.concentration }))
        .reverse()
      : [];
  });
  /** Polluants que l'utilisateur a choisi de surveiller dans son profil. */
  protected readonly surveilles = computed(
    () => this.service.profiles.all().find((p) => p.userId === this.auth.userId())?.pollutantIds ?? [],
  );

  protected readonly conseilDuJour = toSignal(
    this.zoneId.pipe(switchMap((id) => this.service.conseilDuJour(Number(id)).pipe(catchError(() => of(undefined))))),
  );
  /** null pendant la recherche, undefined si elle a échoué. */
  private readonly trouvees = toSignal(
    toObservable(this.zone).pipe(
      switchMap((zone) => zone
        ? this.service.sourcesProches(zone.latitude, zone.longitude).pipe(catchError(() => of(undefined)), startWith(null))
        : of(null)),
    ),
    { initialValue: null },
  );
  protected readonly etatRecherche = computed(() => {
    const trouvees = this.trouvees();
    return trouvees ? 'faite' : trouvees === null ? 'en cours' : 'erreur';
  });
  protected readonly sources = computed(() => {
    const zone = this.zone();
    return zone ? this.service.sourcesAutour(zone.latitude, zone.longitude, this.trouvees() ?? [], zone.id) : [];
  });
  protected readonly markers = computed<MapMarker[]>(() => {
    const zone = this.zone();
    if (!zone) return [];
    const indice = this.service.qualite(zone.id)?.indice;
    return [
      ...this.sources().map(sourceMarker),
      { latitude: zone.latitude, longitude: zone.longitude, label: zone.nom, color: indice ? COULEURS_INDICE[indice] : 'var(--text-soft)' },
    ];
  });
}
