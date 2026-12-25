import { Component, computed, inject } from '@angular/core';
import { MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { RefugesService } from '../../services/refuges.service';

@Component({
  selector: 'app-shelter-map',
  imports: [MapView, PageHeader],
  templateUrl: './shelter-map.html',
  styleUrl: './shelter-map.css',
})
export class ShelterMap {
  protected readonly service = inject(RefugesService);
  protected readonly markers = computed(() =>
    this.service.shelters.all().map((s) => ({ latitude: s.latitude, longitude: s.longitude, label: s.nom, text: String(s.placesLibres) })),
  );
}
