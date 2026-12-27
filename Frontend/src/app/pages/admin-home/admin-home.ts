import { Component, computed, inject } from '@angular/core';
import { AirService } from '../../features/air/services/air.service';
import { ForecastsService } from '../../features/forecasts/services/forecasts.service';
import { IngestionService } from '../../features/ingestion/services/ingestion.service';
import { RefugesService } from '../../features/refuges/services/refuges.service';
import { ReportsService } from '../../features/reports/services/reports.service';
import { StationsService } from '../../features/stations/services/stations.service';
import { TripsService } from '../../features/trips/services/trips.service';
import { MapView } from '../../shared/components/map/map';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { StatCard } from '../../shared/components/stat-card/stat-card';
import { CellPipe } from '../../shared/pipes/cell.pipe';
import { toLabel } from '../../shared/models/table-config';

@Component({
  selector: 'app-admin-home',
  imports: [CellPipe, MapView, PageHeader, StatCard],
  templateUrl: './admin-home.html',
  styleUrl: './admin-home.css',
})
export class AdminHome {
  private readonly refuges = inject(RefugesService);
  private readonly ingestion = inject(IngestionService);
  private readonly forecasts = inject(ForecastsService);
  private readonly stationsService = inject(StationsService);
  private readonly reports = inject(ReportsService);
  private readonly air = inject(AirService);
  private readonly trips = inject(TripsService);

  protected readonly stats = computed(() => [
    { label: 'Abris ouverts', icon: 'shelter', link: 'refuges', value: this.refuges.shelters.all().filter((s) => s.ouvert).length },
    { label: 'Demandes en attente', icon: 'shelter', link: 'refuges', value: this.refuges.requests.all().filter((r) => r.statut === 'EN_ATTENTE').length },
    { label: 'Sources actives', icon: 'data', link: 'ingestion', value: this.ingestion.providers.all().filter((p) => p.actif).length },
    { label: 'Erreurs à traiter', icon: 'data', link: 'ingestion', value: this.ingestion.errors.all().filter((e) => !e.traite).length },
    { label: 'Villes suivies', icon: 'cloud', link: 'previsions', value: this.forecasts.cities.all().length },
    { label: 'Stations en ligne', icon: 'station', link: 'stations', value: this.stationsService.stations.all().filter((s) => s.statut === 'EN_LIGNE').length },
    { label: 'Signalements à valider', icon: 'alert', link: 'signalements', value: this.reports.reports.all().filter((r) => r.statut === 'EN_ATTENTE').length },
    { label: 'Zones de vigilance', icon: 'alert', link: 'signalements', value: this.reports.vigilance.all().length },
    { label: 'Zones d’air', icon: 'wind', link: 'air', value: this.air.zones.all().length },
    { label: 'Destinations', icon: 'map', link: 'voyages', value: this.trips.destinations.all().length },
    { label: 'Voyages', icon: 'map', link: 'voyages', value: this.trips.trips.all().length },
  ]);

  protected readonly markers = computed(() =>
    this.stationsService.stations.all().map((s) => ({ latitude: s.latitude, longitude: s.longitude, label: s.nom, text: s.zoneId })),
  );

  protected readonly activity = computed(() =>
    [
      ...this.reports.reports.all().map((r) => ({ date: r.dateCreation, text: `Signalement : ${toLabel(r.type)} (${r.zoneId})` })),
      ...this.refuges.requests.all().map((r) => ({ date: r.dateCreation, text: `Demande d’aide : ${toLabel(r.typeAide)} (${r.zoneId})` })),
      ...this.ingestion.jobs.all().map((j) => ({ date: j.dateDebut, text: `Collecte : ${toLabel(j.statut)}` })),
    ]
      // Ingestion envoie des dates UTC (…Z), les autres services des dates locales
      .sort((a, b) => Date.parse(b.date) - Date.parse(a.date))
      .slice(0, 6),
  );

  protected readonly dateColumn = { key: 'date', label: 'Date', type: 'datetime' as const };
}
