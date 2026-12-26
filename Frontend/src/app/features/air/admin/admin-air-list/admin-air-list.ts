import { DatePipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminList } from '../../../../shared/components/admin-list/admin-list';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { IndiceQualiteAir } from '../../models/air.models';
import { AirService } from '../../services/air.service';
import { airTables } from '../air.tables';

const NIVEAUX = Object.values(IndiceQualiteAir);

@Component({
  selector: 'app-admin-air-list',
  imports: [AdminList, DatePipe, RouterLink, StatusBadge],
  templateUrl: './admin-air-list.html',
  styleUrl: './admin-air-list.css',
})
export class AdminAirList {
  private readonly service = inject(AirService);
  protected readonly tables = airTables(this.service);

  /** Zones qui ne sont pas « Bon », les plus polluées d'abord. */
  protected readonly watched = computed(() =>
    this.service.qualites()
      .filter((q) => !q.ancienne && q.indice !== IndiceQualiteAir.BON)
      .sort((a, b) => NIVEAUX.indexOf(b.indice) - NIVEAUX.indexOf(a.indice))
      .slice(0, 5),
  );
  protected readonly lastUpdate = computed(() => this.service.qualites().map((q) => q.dateMesure).sort().at(-1));
  protected readonly stale = computed(() => this.service.qualites().filter((q) => q.ancienne).length);
  protected readonly sent = computed(() => this.count('ENVOYE'));
  protected readonly pending = computed(() => this.count('EN_ATTENTE'));
  protected readonly failed = computed(() => this.count('ECHEC'));

  private count(statut: string): number {
    return this.service.alertes().filter((a) => a.statut === statut).length;
  }
}
