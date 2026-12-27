import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { zoneName } from '../../../../shared/data/zones';
import { toLabel } from '../../../../shared/models/table-config';
import { StationsService } from '../../services/stations.service';

/** Page publique et page utilisateur : carte des stations. */
@Component({
  selector: 'app-station-list',
  imports: [MapView, PageHeader, RouterLink, StatusBadge],
  templateUrl: './station-list.html',
  styleUrl: './station-list.css',
})
export class StationList {
  protected readonly service = inject(StationsService);
  protected readonly auth = inject(AuthService);
  protected readonly markers = computed(() =>
    this.service.stations.all().map((s) => ({ latitude: s.latitude, longitude: s.longitude, label: s.nom, text: `${zoneName(s.zoneId)} · ${toLabel(s.statut)}` })),
  );
  protected readonly zoneName = zoneName;

  constructor() {
    this.service.watch(() => this.service.load());
  }
}
