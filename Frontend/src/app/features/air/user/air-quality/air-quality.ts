import { DatePipe, NgTemplateOutlet } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, of, switchMap } from 'rxjs';
import { AuthService } from '../../../../core/auth/auth.service';
import { ConfirmDialog } from '../../../../shared/components/confirm-dialog/confirm-dialog';
import { MapMarker, MapPoint, MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { enumOptions, toLabel } from '../../../../shared/models/table-config';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { AirZone, COULEURS_INDICE, IndiceQualiteAir, OrigineZone, SourceAffichee, sourceMarker } from '../../models/air.models';
import { AirService } from '../../services/air.service';
import { AlertToggle } from '../alert-toggle/alert-toggle';
import { DailyAdvice } from '../daily-advice/daily-advice';
import { OfficialAdvice } from '../official-advice/official-advice';
import { PointPanel } from '../point-panel/point-panel';

/** « gabes » doit trouver « Gabès ». */
const sansAccents = (text: string) => text.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();

/** Carte du monde, zones personnelles, zones publiques et conseil du jour. */
@Component({
  selector: 'app-air-quality',
  imports: [AlertToggle, ConfirmDialog, DailyAdvice, DatePipe, LabelPipe, MapView, NgTemplateOutlet, OfficialAdvice, PageHeader, PointPanel, RouterLink, StatusBadge],
  templateUrl: './air-quality.html',
  styleUrl: './air-quality.css',
})
export class AirQuality {
  protected readonly service = inject(AirService);
  protected readonly auth = inject(AuthService);
  protected readonly deleting = signal(false);
  protected readonly removing = signal<AirZone | undefined>(undefined);
  protected readonly search = signal('');
  protected readonly point = signal<MapPoint | undefined>(undefined);
  protected readonly sources = signal<SourceAffichee[]>([]);
  protected readonly legend = enumOptions(IndiceQualiteAir).map((o) => ({ label: o.label, color: COULEURS_INDICE[o.value as IndiceQualiteAir] }));

  private readonly zones = computed(() =>
    this.service.zones.all().map((zone) => ({ zone, qualite: this.service.qualite(zone.id) })),
  );
  /** L'administrateur voit aussi les zones des utilisateurs : pour lui, elles restent dans la liste générale. */
  protected readonly mine = computed(() =>
    this.auth.isAdmin() ? [] : this.zones().filter(({ zone }) => zone.origine === OrigineZone.UTILISATEUR),
  );
  protected readonly others = computed(() => {
    const term = sansAccents(this.search().trim());
    const mine = this.mine();
    return this.zones().filter((entry) => !mine.includes(entry) && sansAccents(entry.zone.nom).includes(term));
  });

  protected readonly markers = computed<MapMarker[]>(() => {
    const point = this.point();
    return [
      ...this.zones().map(({ zone, qualite }) => ({
        id: zone.id, latitude: zone.latitude, longitude: zone.longitude,
        label: `${zone.nom} : ${qualite ? toLabel(qualite.indice) : 'aucune mesure'}${qualite?.ancienne ? ' (donnée ancienne)' : ''}`,
        color: qualite && !qualite.ancienne ? COULEURS_INDICE[qualite.indice] : 'var(--text-soft)',
      })),
      ...this.sources().map(sourceMarker),
      ...(point ? [{ ...point, text: '📍', color: 'var(--navy)', label: 'Endroit choisi' }] : []),
    ];
  });

  protected readonly profile = computed(() => this.service.profiles.all().find((p) => p.userId === this.auth.userId()));
  /** Zone du conseil : celle choisie, sinon la première zone personnelle, sinon Tunis. */
  private readonly chosenId = signal<number | undefined>(undefined);
  protected readonly adviceZone = computed(() => {
    const zones = this.service.zones.all();
    return zones.find((z) => z.id === this.chosenId()) ?? this.mine()[0]?.zone ?? zones.find((z) => z.nom === 'Tunis') ?? zones[0];
  });
  protected readonly conseil = toSignal(
    // Relu aussi quand le profil ou les mesures changent.
    toObservable(computed(() => ({ zone: this.adviceZone(), profile: this.profile()?.profil, qualites: this.service.qualites() }))).pipe(
      switchMap(({ zone }) => (zone ? this.service.conseilDuJour(zone.id).pipe(catchError(() => of(undefined))) : of(undefined))),
    ),
  );

  protected choose(id: string): void {
    this.chosenId.set(Number(id));
  }

  protected select(point: MapPoint): void {
    this.sources.set([]);
    this.point.set(point);
  }

  protected closePoint(): void {
    this.point.set(undefined);
    this.sources.set([]);
  }

  protected deleteProfile(): void {
    const profile = this.profile();
    if (profile) this.service.profiles.remove(profile.id);
    this.deleting.set(false);
  }

  protected removeZone(): void {
    const zone = this.removing();
    if (zone) this.service.retirerDeMesZones(zone.id);
    this.removing.set(undefined);
  }
}
