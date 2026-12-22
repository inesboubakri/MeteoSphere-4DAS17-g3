import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { InfoCard } from '../../../../shared/components/info-card/info-card';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { Column } from '../../../../shared/models/table-config';
import { IngestionService } from '../../services/ingestion.service';

@Component({
  selector: 'app-observation-details',
  imports: [InfoCard, PageHeader, RouterLink],
  templateUrl: './observation-details.html',
  styleUrl: './observation-details.css',
})
export class ObservationDetails {
  private readonly service = inject(IngestionService);
  readonly id = input<string>();
  protected readonly observation = computed(() => this.service.observations.find(this.id()));
  protected readonly columns: Column[] = [
    { key: 'zoneId', label: 'Zone', value: (r) => this.service.zoneName(r['zoneId']) },
    { key: 'payload', label: 'Données' },
    { key: 'dateReception', label: 'Reçue le', type: 'datetime' },
  ];
}
