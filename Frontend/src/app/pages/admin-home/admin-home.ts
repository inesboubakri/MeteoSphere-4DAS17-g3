import { DatePipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { COULEURS_INDICE, IndiceQualiteAir } from '../../features/air/models/air.models';
import { AirService } from '../../features/air/services/air.service';
import { ForecastsService } from '../../features/forecasts/services/forecasts.service';
import { IngestionService } from '../../features/ingestion/services/ingestion.service';
import { AIDE_ICONS } from '../../features/refuges/models/refuge.models';
import { RefugesService } from '../../features/refuges/services/refuges.service';
import { PHENOMENE_ICONS } from '../../features/reports/models/report.models';
import { ReportsService } from '../../features/reports/services/reports.service';
import { StationsService } from '../../features/stations/services/stations.service';
import { TripsService } from '../../features/trips/services/trips.service';
import { Icon } from '../../shared/components/icon/icon';
import { MapView } from '../../shared/components/map/map';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { StatCard } from '../../shared/components/stat-card/stat-card';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';
import { zoneName } from '../../shared/data/zones';
import { toLabel } from '../../shared/models/table-config';
import { LabelPipe } from '../../shared/pipes/label.pipe';

interface Source<T> {
  all(): T[];
  loaded(): boolean;
}
/** « — » tant que le microservice n'a pas répondu : un zéro serait faux. */
const count = <T>(source: Source<T>, ok: (item: T) => boolean = () => true) => (source.loaded() ? source.all().filter(ok).length : '—');
/** « 6 / 7 » : les éléments qui marchent, sur tous. */
const share = <T>(source: Source<T>, ok: (item: T) => boolean) => (source.loaded() ? `${count(source, ok)} / ${count(source)}` : '—');

@Component({
  selector: 'app-admin-home',
  imports: [DatePipe, Icon, LabelPipe, MapView, PageHeader, RouterLink, StatCard, StatusBadge],
  templateUrl: './admin-home.html',
  styleUrl: './admin-home.css',
})
export class AdminHome {
  private readonly refuges = inject(RefugesService);
  private readonly ingestion = inject(IngestionService);
  private readonly forecasts = inject(ForecastsService);
  private readonly stations = inject(StationsService);
  private readonly reports = inject(ReportsService);
  private readonly air = inject(AirService);
  private readonly trips = inject(TripsService);

  /** Ce qui attend une décision de l'administrateur. */
  protected readonly todo = computed(() => [
    { label: 'Signalements à valider', icon: 'alert', tone: 'orange', link: 'signalements', tab: 'reports', value: count(this.reports.reports, (r) => r.statut === 'EN_ATTENTE') },
    { label: 'Demandes en attente', icon: 'users', tone: 'red', link: 'refuges', tab: 'requests', value: count(this.refuges.requests, (r) => r.statut === 'EN_ATTENTE') },
    { label: 'Volontaires à valider', icon: 'medal', tone: 'green', link: 'refuges', tab: 'volunteers', value: count(this.refuges.volunteers, (v) => !v.valide) },
    { label: 'Erreurs de collecte', icon: 'data', tone: 'purple', link: 'ingestion', tab: 'providers', value: count(this.ingestion.errors, (e) => !e.traite) },
  ]);

  protected readonly figures = computed(() => [
    { label: 'Stations en ligne', link: 'stations', value: share(this.stations.stations, (s) => s.statut === 'EN_LIGNE') },
    { label: 'Abris ouverts', link: 'refuges', value: share(this.refuges.shelters, (s) => s.ouvert) },
    { label: 'Sources actives', link: 'ingestion', value: share(this.ingestion.providers, (p) => p.actif) },
    { label: 'Zones de vigilance', link: 'signalements', value: count(this.reports.vigilance) },
    { label: 'Zones d’air', link: 'air', value: count(this.air.zones) },
    { label: 'Villes suivies', link: 'previsions', value: count(this.forecasts.cities) },
    { label: 'Destinations', link: 'voyages', value: count(this.trips.destinations) },
    { label: 'Voyages', link: 'voyages', value: count(this.trips.trips) },
  ]);

  /** Nombre de zones à chaque niveau de qualité de l'air. */
  protected readonly levels = computed(() =>
    Object.values(IndiceQualiteAir).map((level) => ({ level, color: COULEURS_INDICE[level], count: this.air.qualites().filter((q) => q.indice === level).length })),
  );

  protected readonly polluted = computed(() => this.air.plusPolluees(3));

  /** Abris ouverts, les plus remplis d'abord. */
  protected readonly shelters = computed(() =>
    this.refuges.shelters.all().filter((s) => s.ouvert)
      .map((s) => ({ ...s, taken: s.capacite - s.placesLibres, rate: (100 * (s.capacite - s.placesLibres)) / (s.capacite || 1) }))
      .sort((a, b) => b.rate - a.rate)
      .slice(0, 6),
  );

  protected readonly markers = computed(() =>
    this.stations.stations.all().map((s) => ({
      latitude: s.latitude, longitude: s.longitude, label: `${s.nom} : ${toLabel(s.statut)}`,
      color: s.statut === 'EN_LIGNE' ? 'var(--green)' : s.statut === 'EN_MAINTENANCE' ? 'var(--yellow)' : 'var(--danger)',
    })),
  );

  protected readonly activity = computed(() =>
    [
      ...this.reports.reports.all().map((r) => ({ date: r.dateCreation, icon: PHENOMENE_ICONS[r.type], tone: 'orange', title: toLabel(r.type), text: `Signalement, ${zoneName(r.zoneId)}` })),
      ...this.refuges.requests.all().map((r) => ({ date: r.dateCreation, icon: AIDE_ICONS[r.typeAide], tone: 'red', title: toLabel(r.typeAide), text: `Demande d’aide, ${zoneName(r.zoneId)}` })),
      ...this.ingestion.jobs.all().map((j) => ({ date: j.dateDebut, icon: 'data', tone: '', title: 'Collecte météo', text: toLabel(j.statut) })),
    ]
      // Ingestion envoie des dates UTC (…Z), les autres services des dates locales
      .sort((a, b) => Date.parse(b.date) - Date.parse(a.date))
      .slice(0, 6),
  );
}
