import { Component, computed, inject, signal } from '@angular/core';
import { Icon } from '../../../../shared/components/icon/icon';
import { MapPoint, MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { zoneName } from '../../../../shared/data/zones';
import { STOCK_ICONS } from '../../models/refuge.models';
import { RefugesService } from '../../services/refuges.service';

/** Page publique : les abris, leurs places libres et leurs réserves. */
@Component({
  selector: 'app-shelter-map',
  imports: [Icon, MapView, PageHeader],
  templateUrl: './shelter-map.html',
  styleUrl: './shelter-map.css',
})
export class ShelterMap {
  private readonly service = inject(RefugesService);
  protected readonly zoneName = zoneName;
  protected readonly icons = STOCK_ICONS;
  /** Abri choisi dans la liste : la carte s'y déplace. */
  protected readonly focus = signal<MapPoint | undefined>(undefined);

  protected readonly loaded = this.service.shelters.loaded;
  /** Abris ouverts d'abord, puis ceux qui ont le plus de places. */
  protected readonly shelters = computed(() =>
    this.service.shelters.all()
      .map((shelter) => ({
        shelter,
        free: shelter.ouvert ? shelter.placesLibres : 0,
        percent: shelter.ouvert && shelter.capacite ? (100 * shelter.placesLibres) / shelter.capacite : 0,
        supplies: this.service.supplies.all().filter((supply) => supply.idShelter === shelter.idShelter && supply.quantite > 0),
      }))
      .sort((a, b) => Number(b.shelter.ouvert) - Number(a.shelter.ouvert) || b.free - a.free),
  );
  protected readonly markers = computed(() =>
    this.shelters().map(({ shelter: s, free }) => ({
      latitude: s.latitude, longitude: s.longitude, label: s.nom, text: s.ouvert ? `${free} places` : 'Fermé',
      color: !s.ouvert ? 'var(--text-soft)' : free ? 'var(--green)' : 'var(--danger)',
    })),
  );
}
