import { Component, DestroyRef, computed, inject } from '@angular/core';
import { MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { zoneName, zonePosition } from '../../../../shared/data/zones';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { NiveauVigilance, VigilanceZone } from '../../models/report.models';
import { ReportsService } from '../../services/reports.service';

const COLORS: Record<NiveauVigilance, string> = { VERT: 'var(--green)', JAUNE: 'var(--yellow)', ORANGE: 'var(--orange)', ROUGE: 'var(--danger)' };

@Component({
  selector: 'app-vigilance-map',
  imports: [LabelPipe, MapView, PageHeader, StatusBadge],
  templateUrl: './vigilance-map.html',
  styleUrl: './vigilance-map.css',
})
export class VigilanceMap {
  protected readonly service = inject(ReportsService);
  protected readonly zoneName = zoneName;
  protected readonly markers = computed(() =>
    // la plus grave en dernier : elle reste visible si une zone a plusieurs risques
    [...this.service.vigilance.all()].sort((a, b) => a.indice - b.indice).flatMap((zone) => {
      const position = zonePosition(zone.zoneId);
      return position
        ? [{ ...position, label: `${zoneName(zone.zoneId)} : ${zone.cause}`, text: zone.niveau, color: COLORS[zone.niveau] }]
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
