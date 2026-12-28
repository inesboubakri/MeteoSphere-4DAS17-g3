import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { Icon } from '../../../../shared/components/icon/icon';
import { MapPoint, MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { zoneName } from '../../../../shared/data/zones';
import { toLabel } from '../../../../shared/models/table-config';
import { StatutStation } from '../../models/station.models';
import { StationsService } from '../../services/stations.service';

/** Page publique et page utilisateur : carte des stations. */
@Component({
  selector: 'app-station-list',
  imports: [Icon, MapView, PageHeader, RouterLink, StatusBadge],
  templateUrl: './station-list.html',
  styleUrl: './station-list.css',
})
export class StationList {
  protected readonly service = inject(StationsService);
  protected readonly auth = inject(AuthService);
  protected readonly markers = computed(() =>
    this.service.stations.all().map((s) => ({
      latitude: s.latitude, longitude: s.longitude, label: `${s.nom} : ${toLabel(s.statut).toLowerCase()}`, text: zoneName(s.zoneId),
      color: s.statut === StatutStation.EN_LIGNE ? 'var(--green)' : s.statut === StatutStation.EN_MAINTENANCE ? 'var(--yellow)' : 'var(--danger)',
    })),
  );
  protected readonly online = computed(() => this.service.stations.all().filter((s) => s.statut === StatutStation.EN_LIGNE).length);
  /** Station choisie dans la liste : la carte s'y déplace. */
  protected readonly focus = signal<MapPoint | undefined>(undefined);
  protected readonly zoneName = zoneName;

  constructor() {
    this.service.watch(() => this.service.load());
  }
}
