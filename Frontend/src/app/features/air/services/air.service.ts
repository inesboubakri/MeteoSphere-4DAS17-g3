import { HttpClient } from '@angular/common/http';
import { Injectable, effect, inject, signal, untracked } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { API_URL } from '../../../core/http/api';
import { HttpCollection } from '../../../shared/data/http-collection';
import {
  AirReading, AirZone, ConseilPersonnalise, HealthAdvice, Pollutant, PollutionSource, SensitivityCache, StatistiqueProfil, ZoneVent,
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

  zoneName(id: number): string {
    return this.zones.find(id)?.nom ?? '—';
  }

  pollutantName(id: number): string {
    return this.pollutants.find(id)?.symbole ?? '—';
  }

  latestReading(zoneId: number): AirReading | undefined {
    return this.readings.all().filter((r) => r.zoneId === zoneId).sort((a, b) => b.dateMesure.localeCompare(a.dateMesure))[0];
  }
}
