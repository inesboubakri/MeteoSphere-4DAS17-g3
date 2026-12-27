import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { forkJoin, Observable } from 'rxjs';
import { Collection } from '../../../shared/data/collection';
import { IngestionError, IngestionJob, MonitoredZone, Provider, RawObservation } from '../models/ingestion.models';
import { INGESTION_API_URL } from '../ingestion.config';

/** Service HTTP du microservice Ingestion. Les collections servent uniquement
 *  de cache réactif pour conserver le fonctionnement des tableaux existants. */
@Injectable({ providedIn: 'root' })
export class IngestionService {
  readonly providers = new Collection<Provider>('idProvider', []);
  readonly zones = new Collection<MonitoredZone>('idZone', []);
  readonly jobs = new Collection<IngestionJob>('idJob', []);
  readonly observations = new Collection<RawObservation>('idObservation', []);
  readonly errors = new Collection<IngestionError>('idError', []);
  readonly loading = signal(false);
  readonly apiError = signal<string | null>(null);

  constructor(private readonly http: HttpClient) {}

  /** Chargement réservé à l'espace administrateur (endpoints protégés ADMIN). */
  loadAdminData(): void {
    this.loading.set(true);
    this.apiError.set(null);
    forkJoin({
      providers: this.http.get<Provider[]>(`${INGESTION_API_URL}/providers`),
      zones: this.http.get<MonitoredZone[]>(`${INGESTION_API_URL}/monitored-zones`),
      jobs: this.http.get<IngestionJob[]>(`${INGESTION_API_URL}/ingestion-jobs`),
      observations: this.http.get<RawObservation[]>(`${INGESTION_API_URL}/raw-observations`),
      errors: this.http.get<IngestionError[]>(`${INGESTION_API_URL}/ingestion-errors`),
    }).subscribe({
      next: (data) => {
        this.providers.setAll(data.providers);
        this.zones.setAll(data.zones);
        this.jobs.setAll(data.jobs);
        this.observations.setAll(data.observations);
        this.errors.setAll(data.errors);
        this.loading.set(false);
      },
      error: (error) => { this.setError(error); this.loading.set(false); },
    });
  }

  /** Endpoint public aux utilisateurs authentifiés USER/ADMIN. */
loadLatestObservations(): void {
  this.loading.set(true);
  this.apiError.set(null);

  forkJoin({
    observations: this.http.get<RawObservation[]>(
      `${INGESTION_API_URL}/raw-observations/latest`
    ),
    zones: this.http.get<MonitoredZone[]>(
      `${INGESTION_API_URL}/monitored-zones`
    ),
  }).subscribe({
    next: (data) => {
      this.observations.setAll(data.observations);
      this.zones.setAll(data.zones);
      this.loading.set(false);
    },
    error: (error) => {
      this.setError(error);
      this.loading.set(false);
    },
  });
}

  createProvider(value: Partial<Provider>): void {
    this.mutate(this.http.post<Provider>(`${INGESTION_API_URL}/providers`, value));
  }
  updateProvider(id: string, value: Partial<Provider>): void {
    this.mutate(this.http.put<Provider>(`${INGESTION_API_URL}/providers/${id}`, value));
  }
  removeProvider(id: string): void {
    this.mutate(this.http.delete<void>(`${INGESTION_API_URL}/providers/${id}`));
  }

  createZone(value: Partial<MonitoredZone>): void {
    this.mutate(this.http.post<MonitoredZone>(`${INGESTION_API_URL}/monitored-zones`, value));
  }
  updateZone(id: string, value: Partial<MonitoredZone>): void {
    this.mutate(this.http.put<MonitoredZone>(`${INGESTION_API_URL}/monitored-zones/${id}`, value));
  }
  removeZone(id: string): void {
    this.mutate(this.http.delete<void>(`${INGESTION_API_URL}/monitored-zones/${id}`));
  }

  launchJob(providerId: string): void {
    this.mutate(this.http.post<IngestionJob>(`${INGESTION_API_URL}/ingestion-jobs/launch/${providerId}`, {}));
  }
  removeJob(id: string): void {
    this.mutate(this.http.delete<void>(`${INGESTION_API_URL}/ingestion-jobs/${id}`));
  }

  updateObservation(id: string, payload: string): void {
    this.mutate(this.http.put<RawObservation>(`${INGESTION_API_URL}/raw-observations/${id}`, { payload }));
  }
  removeObservation(id: string): void {
    this.mutate(this.http.delete<void>(`${INGESTION_API_URL}/raw-observations/${id}`));
  }

  markErrorProcessed(id: string, processed = true): void {
    this.mutate(this.http.patch<IngestionError>(`${INGESTION_API_URL}/ingestion-errors/${id}/processed?value=${processed}`, {}));
  }
  removeError(id: string): void {
    this.mutate(this.http.delete<void>(`${INGESTION_API_URL}/ingestion-errors/${id}`));
  }

  zoneName(id: string): string {
    return this.zones.find(id)?.nom ?? id;
  }

  private mutate<T>(request: Observable<T>): void {
    this.apiError.set(null);
    request.subscribe({ next: () => this.loadAdminData(), error: (error) => this.setError(error) });
  }

  private setError(error: { status?: number; error?: { message?: string }; message?: string }): void {
    if (error.status === 401) this.apiError.set('Session non autorisée : un jeton Keycloak valide est nécessaire.');
    else if (error.status === 403) this.apiError.set('Accès refusé : vérifiez votre rôle ADMIN ou ADMINISTRATEUR.');
    else if (error.status === 0) this.apiError.set('API Ingestion inaccessible. Vérifiez le démarrage du Gateway et du backend.');
    else this.apiError.set(error.error?.message ?? error.message ?? 'Une erreur est survenue lors de la communication avec le serveur.');
    console.error('Erreur API Ingestion', error);
  }
}
