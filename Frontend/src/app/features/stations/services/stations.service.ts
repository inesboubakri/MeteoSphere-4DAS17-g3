import { HttpClient } from '@angular/common/http';
import { DestroyRef, Injectable, inject, signal } from '@angular/core';
import { AuthService } from '../../../core/auth/auth.service';
import { API_URL } from '../../../core/http/api';
import { ApiCollection } from '../../../shared/data/api-collection';
import { MaintenanceIntervention, Measurement, Sensor, SensorStats, Station } from '../models/station.models';

/** Données du microservice Stations & IoT, lues à travers le Gateway. */
@Injectable({ providedIn: 'root' })
export class StationsService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);

  readonly stations = this.collection<Station>('stations', 'idStation');
  readonly sensors = this.collection<Sensor>('sensors', 'idSensor');
  readonly measurements = this.collection<Measurement>('measurements', 'idMeasurement');
  readonly interventions = this.collection<MaintenanceIntervention>('maintenance-interventions', 'idIntervention');
  readonly stats = signal<SensorStats[]>([]);

  constructor() {
    this.load();
  }

  /** La carte est publique ; les capteurs demandent un compte, les interventions un admin. */
  load(): void {
    this.stations.load();
    if (this.auth.isLoggedIn()) this.sensors.load();
    // ponytail: l'admin reçoit les 500 dernières mesures de tous les capteurs, lire par capteur s'il y en a beaucoup plus
    if (this.auth.isAdmin()) [this.measurements, this.interventions].forEach((c) => c.load());
  }

  /** Mesures et statistiques d'une seule station. */
  loadStation(idStation: string): void {
    this.stations.load();
    this.sensors.load();
    this.measurements.list({ idStation }).subscribe({ next: (list) => this.measurements.set(list), error: () => undefined });
    this.http.get<SensorStats[]>(`${API_URL}/stations/${idStation}/stats`)
      .subscribe({ next: (list) => this.stats.set(list), error: () => undefined });
  }

  /** À appeler dans le constructeur d'une page : relit maintenant, puis chaque minute. */
  watch(read: () => void): void {
    read();
    const timer = setInterval(read, 60_000);
    inject(DestroyRef).onDestroy(() => clearInterval(timer));
  }

  sensorsOf(idStation: string): Sensor[] {
    return this.sensors.all().filter((s) => s.idStation === idStation);
  }

  measurementsOf(idSensor: string): Measurement[] {
    return this.measurements.all().filter((m) => m.idSensor === idSensor);
  }

  private collection<T extends object>(path: string, idKey: keyof T & string): ApiCollection<T> {
    return new ApiCollection<T>(this.http, { url: `${API_URL}/${path}`, idKey, changed: () => this.load() });
  }
}
