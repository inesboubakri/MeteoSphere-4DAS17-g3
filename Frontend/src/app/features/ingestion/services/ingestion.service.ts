import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { API_URL } from '../../../core/http/api';
import { ApiCollection } from '../../../shared/data/api-collection';
import { zoneName } from '../../../shared/data/zones';
import { IngestionError, IngestionJob, MonitoredZone, Provider, RawObservation } from '../models/ingestion.models';

/** Données du microservice Ingestion, lues à travers le Gateway. */
@Injectable({ providedIn: 'root' })
export class IngestionService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);

  readonly providers = this.collection<Provider>('providers', 'idProvider');
  readonly zones = this.collection<MonitoredZone>('monitored-zones', 'idZone');
  readonly jobs = this.collection<IngestionJob>('ingestion-jobs', 'idJob');
  readonly observations = this.collection<RawObservation>('raw-observations', 'idObservation', ({ payload }) => ({ payload }));
  readonly errors = this.collection<IngestionError>('ingestion-errors', 'idError');

  constructor() {
    this.load();
  }

  load(): void {
    if (!this.auth.isLoggedIn()) return;
    this.zones.load();
    this.loadObservations();
    if (this.auth.isAdmin()) [this.providers, this.jobs, this.errors].forEach((c) => c.load());
  }

  /** L'admin lit les 500 dernières observations, un utilisateur les 100 dernières. */
  loadObservations(): void {
    this.observations.list({}, `${API_URL}/raw-observations${this.auth.isAdmin() ? '' : '/latest'}`)
      .subscribe({ next: (list) => this.observations.set(list), error: () => undefined });
  }

  zoneName(id: string): string {
    return this.zones.find(id)?.nom ?? zoneName(id);
  }

  /** Lance une vraie collecte : une observation par zone active. */
  launchJob(idProvider: string): void {
    this.send(this.http.post(`${API_URL}/ingestion-jobs/launch/${idProvider}`, null));
  }

  markErrorProcessed(idError: string): void {
    this.send(this.http.patch(`${API_URL}/ingestion-errors/${idError}/processed`, null));
  }

  private send(request: Observable<unknown>): void {
    request.subscribe({ next: () => this.load(), error: () => undefined });
  }

  private collection<T extends object>(path: string, idKey: keyof T & string, toApi?: (item: T) => object): ApiCollection<T> {
    return new ApiCollection<T>(this.http, { url: `${API_URL}/${path}`, idKey, changed: () => this.load(), toApi });
  }
}
