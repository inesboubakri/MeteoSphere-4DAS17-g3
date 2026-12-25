import { Injectable } from '@angular/core';
import { Collection } from '../../../shared/data/collection';
import { IngestionError, IngestionJob, MonitoredZone, Provider, RawObservation, StatutJob } from '../models/ingestion.models';

/**
 * Données fictives en mémoire.
 * Futur gateway : http://localhost:8080/api/observations/** et http://localhost:8080/api/providers/**
 */
@Injectable({ providedIn: 'root' })
export class IngestionService {
  readonly providers = new Collection<Provider>('idProvider', [
    { idProvider: 'p1', nom: 'Open-Meteo', urlBase: 'https://api.open-meteo.com', frequenceSecondes: 60, actif: true },
    { idProvider: 'p2', nom: 'OpenWeatherMap', urlBase: 'https://api.openweathermap.org', frequenceSecondes: 300, actif: false },
  ]);

  readonly zones = new Collection<MonitoredZone>('idZone', [
    { idZone: 'TUN', nom: 'Tunis', latitude: 36.8, longitude: 10.18, actif: true },
    { idZone: 'SFX', nom: 'Sfax', latitude: 34.74, longitude: 10.76, actif: true },
    { idZone: 'BIZ', nom: 'Bizerte', latitude: 37.27, longitude: 9.87, actif: true },
    { idZone: 'SOU', nom: 'Sousse', latitude: 35.83, longitude: 10.64, actif: true },
    { idZone: 'GAB', nom: 'Gabès', latitude: 33.88, longitude: 10.1, actif: true },
    { idZone: 'JEN', nom: 'Jendouba', latitude: 36.5, longitude: 8.78, actif: true },
  ]);

  readonly jobs = new Collection<IngestionJob>('idJob', [
    { idJob: 'j1', idProvider: 'p1', dateDebut: '2026-12-22T08:00', dateFin: '2026-12-22T08:01', statut: StatutJob.SUCCES, nbObservations: 3 },
    { idJob: 'j2', idProvider: 'p2', dateDebut: '2026-12-22T07:00', dateFin: '2026-12-22T07:00', statut: StatutJob.ECHEC, nbObservations: 0 },
  ]);

  readonly observations = new Collection<RawObservation>('idObservation', [
    { idObservation: 'o1', idJob: 'j1', zoneId: 'TUN', payload: '{"temperature":17,"humidite":68}', dateReception: '2026-12-22T08:01' },
    { idObservation: 'o2', idJob: 'j1', zoneId: 'SFX', payload: '{"temperature":19,"humidite":60}', dateReception: '2026-12-22T08:01' },
    { idObservation: 'o3', idJob: 'j1', zoneId: 'BIZ', payload: '{"temperature":15,"humidite":80}', dateReception: '2026-12-22T08:01' },
    { idObservation: 'o4', idJob: 'j1', zoneId: 'SOU', payload: '{"temperature":18,"humidite":65}', dateReception: '2026-12-22T08:01' },
    { idObservation: 'o5', idJob: 'j1', zoneId: 'GAB', payload: '{"temperature":20,"humidite":57}', dateReception: '2026-12-22T08:01' },
    { idObservation: 'o6', idJob: 'j1', zoneId: 'JEN', payload: '{"temperature":11,"humidite":91}', dateReception: '2026-12-22T08:01' },
  ]);

  readonly errors = new Collection<IngestionError>('idError', [
    { idError: 'e1', idJob: 'j2', message: 'Clé API refusée', codeHttp: 401, dateErreur: '2026-12-22T07:00', traite: false },
  ]);

  zoneName(id: string): string {
    return this.zones.find(id)?.nom ?? id;
  }

  /** Simule une collecte : une observation par zone active. */
  launchJob(idProvider: string): void {
    const now = new Date().toISOString().slice(0, 16);
    const active = this.zones.all().filter((z) => z.actif);
    const job = this.jobs.add({ idProvider, dateDebut: now, dateFin: now, statut: StatutJob.SUCCES, nbObservations: active.length });
    active.forEach((zone) =>
      this.observations.add({ idJob: job.idJob, zoneId: zone.idZone, payload: '{"temperature":18}', dateReception: now }),
    );
  }

  removeJob(idJob: string): void {
    this.observations.removeWhere((o) => o.idJob === idJob);
    this.errors.removeWhere((e) => e.idJob === idJob);
    this.jobs.remove(idJob);
  }

  removeProvider(idProvider: string): void {
    this.jobs.all().filter((j) => j.idProvider === idProvider).forEach((j) => this.removeJob(j.idJob));
    this.providers.remove(idProvider);
  }

  removeZone(idZone: string): void {
    this.observations.removeWhere((o) => o.zoneId === idZone);
    this.zones.remove(idZone);
  }
}
