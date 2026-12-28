import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { Icon } from '../../../../shared/components/icon/icon';
import { InfoCard } from '../../../../shared/components/info-card/info-card';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { zoneName } from '../../../../shared/data/zones';
import { Column, toLabel } from '../../../../shared/models/table-config';
import { StatutAide } from '../../models/refuge.models';
import { RefugesService } from '../../services/refuges.service';

@Component({
  selector: 'app-request-details',
  imports: [Icon, InfoCard, PageHeader, RouterLink],
  templateUrl: './request-details.html',
  styleUrl: './request-details.css',
})
export class RequestDetails {
  private readonly service = inject(RefugesService);
  private readonly auth = inject(AuthService);
  readonly id = input<string>();

  protected readonly request = computed(() => {
    const request = this.service.requests.find(this.id());
    return request?.userId === this.auth.userId() ? request : undefined;
  });
  /** Avancement de la demande ; 0 si elle est annulée. */
  protected readonly step = computed(() => [StatutAide.EN_ATTENTE, StatutAide.AFFECTEE, StatutAide.RESOLUE].indexOf(this.request()?.statut ?? StatutAide.ANNULEE) + 1);
  protected readonly steps = [
    { label: 'Demande reçue', icon: 'clock' }, { label: 'Aide affectée', icon: 'users' }, { label: 'Demande résolue', icon: 'check' },
  ];
  protected readonly columns: Column[] = [
    { key: 'typeAide', label: 'Type', value: (r) => toLabel(r['typeAide']) },
    { key: 'urgence', label: 'Urgence', type: 'badge' },
    { key: 'statut', label: 'Statut', type: 'badge' },
    { key: 'zoneId', label: 'Zone', value: (r) => zoneName(r['zoneId']) },
    { key: 'idShelter', label: 'Abri affecté', value: (r) => this.service.shelterName(r['idShelter']) },
    { key: 'dateCreation', label: 'Créée le', type: 'datetime' },
  ];
}
