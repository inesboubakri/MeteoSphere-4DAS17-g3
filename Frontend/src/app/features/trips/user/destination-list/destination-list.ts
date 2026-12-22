import { Component, computed, inject } from '@angular/core';
import { MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { TripsService } from '../../services/trips.service';

@Component({
  selector: 'app-destination-list',
  imports: [LabelPipe, MapView, PageHeader],
  templateUrl: './destination-list.html',
  styleUrl: './destination-list.css',
})
export class DestinationList {
  protected readonly service = inject(TripsService);

  protected readonly cards = computed(() =>
    this.service.destinations.all().map((destination) => ({
      destination,
      climates: this.service.climates.all().filter((c) => c.idDestination === destination.idDestination),
    })),
  );

  protected readonly markers = computed(() =>
    this.service.destinations.all().map((d) => ({ latitude: d.latitude, longitude: d.longitude, label: d.nom, text: d.nom })),
  );
}
