import { DatePipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { IngestionService } from '../../services/ingestion.service';

@Component({
  selector: 'app-observation-list',
  imports: [DatePipe, PageHeader, RouterLink],
  templateUrl: './observation-list.html',
  styleUrl: './observation-list.css',
})
export class ObservationList {
  protected readonly service = inject(IngestionService);
  /** Dernière observation de chaque zone. */
  protected readonly latest = computed(() => {
    const newestFirst = [...this.service.observations.all()].sort((a, b) => b.dateReception.localeCompare(a.dateReception));
    return newestFirst.filter((o, i) => newestFirst.findIndex((other) => other.zoneId === o.zoneId) === i);
  });
}
