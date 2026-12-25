import { HttpClient } from '@angular/common/http';
import { Injectable, effect, inject, signal, untracked } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { API_URL } from '../../../core/http/api';
import { HttpCollection } from '../../../shared/data/http-collection';
import {
  AirReading, AirZone, ConseilPersonnalise, HealthAdvice, IndiceQualiteAir, PageOf, Pollutant, PollutionMoyenne, PollutionSource,
  ProfilSante, SensitivityCache, StatistiqueProfil, TopZone, TypeSourcePollution, TypeZone, ZoneVent,
} from '../models/air.models';

/** Données du microservice Air & Santé, lues à travers le Gateway. */
@Injectable({ providedIn: 'root' })
export class AirService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly reload = () => this.load();

  readonly zones = new HttpCollection<AirZone>(this.http, `${API_URL}/air-zones`, this.reload);
  readonly sources = new HttpCollection<PollutionSource>(this.http, `${API_URL}/pollution-sources`, this.reload);
  readonly pollutants = new HttpCollection<Pollutant>(this.http, `${API_URL}/pollutants`, this.reload);
  readonly readings = new HttpCollection<AirReading>(this.http, `${API_URL}/air-readings`, this.reload);
  readonly advices = new HttpCollection<HealthAdvice>(this.http, `${API_URL}/health-advices`, this.reload);
  /** Tous les profils pour l'administrateur ; seulement le sien pour un utilisateur. */
  readonly profiles = new HttpCollection<SensitivityCache>(this.http, `${API_URL}/sensitivity-caches`, this.reload);
  readonly statistics = signal<StatistiqueProfil[]>([]);

  constructor() {
    // Le Gateway demande un token : on charge les données après la connexion.
    effect(() => {
      if (this.auth.isLoggedIn()) untracked(this.reload);
    });
  }

  load(): void {
    this.zones.load();
    this.sources.load();
    this.pollutants.load();
    this.readings.load();
    this.advices.load();
    if (this.auth.isAdmin()) {
      this.profiles.load();
      this.http.get<StatistiqueProfil[]>(`${API_URL}/sensitivity-caches/statistiques`)
        .subscribe({ next: (list) => this.statistics.set(list), error: () => this.statistics.set([]) });
    } else {
      this.http.get<SensitivityCache>(`${API_URL}/sensitivity-caches/user/${this.auth.userId()}`)
        .subscribe({ next: (profile) => this.profiles.set([profile]), error: () => this.profiles.set([]) });
    }
  }

  /** Appel synchrone Air & Santé -> Prévisions (OpenFeign). */
  vent(zoneId: string): Observable<ZoneVent> {
    return this.http.get<ZoneVent>(`${API_URL}/air-zones/${zoneId}/vent`);
  }

  conseils(zoneId: string): Observable<ConseilPersonnalise[]> {
    return this.http.get<ConseilPersonnalise[]>(`${API_URL}/health-advices/personnalises`, {
      params: { userId: this.auth.userId(), zoneId },
    });
  }

  /** API externe Open-Meteo : crée les relevés actuels de la zone. */
  importerOpenMeteo(zoneId: number): void {
    this.http.post(`${API_URL}/air-readings/import/${zoneId}`, null).subscribe({ next: this.reload, error: () => undefined });
  }

  // ===================== Recherches et rapports =====================

  zonesParNom(nom: string): Observable<AirZone[]> {
    return this.http.get<AirZone[]>(`${API_URL}/air-zones/nom`, { params: { nom } });
  }

  zonesParType(type: TypeZone): Observable<AirZone[]> {
    return this.http.get<AirZone[]>(`${API_URL}/air-zones/type`, { params: { type } });
  }

  polluantsParSymbole(symbole: string): Observable<Pollutant[]> {
    return this.http.get<Pollutant[]>(`${API_URL}/pollutants/symbole`, { params: { symbole } });
  }

  sourcesParType(type: TypeSourcePollution): Observable<PollutionSource[]> {
    return this.http.get<PollutionSource[]>(`${API_URL}/pollution-sources/type`, { params: { type } });
  }

  sourcesParPolluant(pollutantId: number): Observable<PollutionSource[]> {
    return this.http.get<PollutionSource[]>(`${API_URL}/pollution-sources/polluant/${pollutantId}`);
  }

  conseilsParNiveauEtProfil(niveau: IndiceQualiteAir, profil: ProfilSante): Observable<HealthAdvice[]> {
    return this.http.get<HealthAdvice[]>(`${API_URL}/health-advices/recherche`, { params: { niveau, profil } });
  }

  moyennes(): Observable<PollutionMoyenne[]> {
    return this.http.get<PollutionMoyenne[]>(`${API_URL}/air-readings/moyenne-zones`);
  }

  topZones(limit: number): Observable<TopZone[]> {
    return this.http.get<TopZone[]>(`${API_URL}/air-readings/top-zones`, { params: { limit } });
  }

  relevesParPeriode(zoneId: number, pollutantId: number, dateDebut: string, dateFin: string): Observable<AirReading[]> {
    return this.http.get<AirReading[]>(`${API_URL}/air-readings/recherche`, { params: { zoneId, pollutantId, dateDebut, dateFin } });
  }

  relevesParIndice(indice: IndiceQualiteAir, page: number, size: number): Observable<PageOf<AirReading>> {
    return this.http.get<PageOf<AirReading>>(`${API_URL}/air-readings/indice`, { params: { indice, page, size } });
  }

  /** Dernier relevé de chaque polluant dans une zone. */
  derniersReleves(zoneId: string): Observable<AirReading[]> {
    return this.http.get<AirReading[]>(`${API_URL}/air-readings/zone/${zoneId}/derniers`);
  }

  // ===================== Affecter / désaffecter =====================

  affecterZone(sourceId: number, zoneId: number): void {
    this.put(`pollution-sources/${sourceId}/affecter-zone/${zoneId}`);
  }

  desaffecterZone(sourceId: number): void {
    this.put(`pollution-sources/${sourceId}/desaffecter-zone`);
  }

  /** Même adresse pour les sources (pollution-sources) et les profils (sensitivity-caches). */
  affecterPolluant(ressource: 'pollution-sources' | 'sensitivity-caches', id: number, pollutantId: number): void {
    this.put(`${ressource}/${id}/affecter-polluant/${pollutantId}`);
  }

  desaffecterPolluant(ressource: 'pollution-sources' | 'sensitivity-caches', id: number, pollutantId: number): void {
    this.put(`${ressource}/${id}/desaffecter-polluant/${pollutantId}`);
  }

  private put(path: string): void {
    this.http.put(`${API_URL}/${path}`, null).subscribe({ next: this.reload, error: () => undefined });
  }

  // ===================== Schedulers (profil dev du backend) =====================

  lancerScheduler(nom: 'depassements-seuil' | 'indices-manquants'): Observable<string> {
    return this.http.post(`${API_URL}/air-readings/scheduler/${nom}`, null, { responseType: 'text' });
  }

  zoneName(id: number | null): string {
    return this.zones.find(id)?.nom ?? '—';
  }

  pollutantName(id: number): string {
    return this.pollutants.find(id)?.symbole ?? '—';
  }

  latestReading(zoneId: number): AirReading | undefined {
    return this.readings.all().filter((r) => r.zoneId === zoneId).sort((a, b) => b.dateMesure.localeCompare(a.dateMesure))[0];
  }
}
