import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { Icon } from '../../../../shared/components/icon/icon';
import { MapPoint, MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { zoneName, zonePosition } from '../../../../shared/data/zones';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { NIVEAU_COLORS, NiveauVigilance, PHENOMENE_ICONS, VigilanceZone } from '../../models/report.models';
import { ReportsService } from '../../services/reports.service';

@Component({
  selector: 'app-vigilance-map',
  imports: [Icon, LabelPipe, MapView, PageHeader, StatusBadge],
  templateUrl: './vigilance-map.html',
  styleUrl: './vigilance-map.css',
})
export class VigilanceMap {
  protected readonly service = inject(ReportsService);
  protected readonly zoneName = zoneName;
  protected readonly zonePosition = zonePosition;
  protected readonly colors = NIVEAU_COLORS;
  protected readonly icons = PHENOMENE_ICONS;
  protected readonly levels = [
    { niveau: NiveauVigilance.VERT, sens: 'pas de danger particulier' }, { niveau: NiveauVigilance.JAUNE, sens: 'soyez attentif' },
    { niveau: NiveauVigilance.ORANGE, sens: 'soyez très vigilant' }, { niveau: NiveauVigilance.ROUGE, sens: 'danger, restez à l’abri' },
  ];
  /** Zone choisie dans la liste : la carte s'y déplace. */
  protected readonly focus = signal<MapPoint | undefined>(undefined);
  protected readonly loaded = this.service.vigilance.loaded;
  /** La plus grave d'abord. */
  protected readonly zones = computed(() => [...this.service.vigilance.all()].sort((a, b) => b.indice - a.indice));
  protected readonly markers = computed(() =>
    // la plus grave en dernier : elle reste visible si une zone a plusieurs risques
    [...this.zones()].reverse().flatMap((zone) => {
      const position = zonePosition(zone.zoneId);
      return position
        ? [{ ...position, label: `${zoneName(zone.zoneId)} : ${zone.cause}`, text: zoneName(zone.zoneId), color: NIVEAU_COLORS[zone.niveau],
            pulse: zone.niveau === NiveauVigilance.ORANGE || zone.niveau === NiveauVigilance.ROUGE }]
        : [];
    }),
  );

  constructor() {
    this.service.loadVigilance();
    const timer = setInterval(() => this.service.loadVigilance(), 30_000);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  /** Bulletins en cours pour cette zone et ce risque. */
  protected bulletinsOf(zone: VigilanceZone) {
    const now = new Date();
    return this.service.bulletins.all().filter((b) => b.zoneId === zone.zoneId && b.typeRisque === zone.typeRisque
      && new Date(b.dateDebut) <= now && new Date(b.dateFin) >= now);
  }
}
