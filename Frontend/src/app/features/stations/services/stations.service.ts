import { Injectable } from '@angular/core';
import { Collection } from '../../../shared/data/collection';
import { MaintenanceIntervention, Measurement, Sensor, Station, StatutStation, TypeCapteur, TypeIntervention } from '../models/station.models';

/**
 * Données fictives en mémoire.
 * Futur gateway : http://localhost:8080/api/stations/** et http://localhost:8080/api/sensors/**
 */
@Injectable({ providedIn: 'root' })
export class StationsService {
  readonly stations = new Collection<Station>('idStation', [
    { idStation: 's1', nom: 'Station Tunis-Carthage', latitude: 36.85, longitude: 10.22, zoneId: 'TUN', statut: StatutStation.EN_LIGNE },
    { idStation: 's2', nom: 'Station Sfax Port', latitude: 34.73, longitude: 10.77, zoneId: 'SFX', statut: StatutStation.EN_MAINTENANCE },
    { idStation: 's3', nom: 'Station Bizerte Nord', latitude: 37.29, longitude: 9.86, zoneId: 'BIZ', statut: StatutStation.EN_LIGNE },
    { idStation: 's4', nom: 'Station Aïn Draham', latitude: 36.78, longitude: 8.69, zoneId: 'JEN', statut: StatutStation.EN_LIGNE },
    { idStation: 's5', nom: 'Station Tozeur Oasis', latitude: 33.92, longitude: 8.13, zoneId: 'TOZ', statut: StatutStation.HORS_LIGNE },
  ]);

  readonly sensors = new Collection<Sensor>('idSensor', [
    { idSensor: 'c1', idStation: 's1', type: TypeCapteur.TEMPERATURE, unite: '°C', statut: StatutStation.EN_LIGNE },
    { idSensor: 'c2', idStation: 's1', type: TypeCapteur.HUMIDITE, unite: '%', statut: StatutStation.EN_LIGNE },
    { idSensor: 'c3', idStation: 's2', type: TypeCapteur.VENT, unite: 'km/h', statut: StatutStation.HORS_LIGNE },
    { idSensor: 'c4', idStation: 's1', type: TypeCapteur.PRESSION, unite: 'hPa', statut: StatutStation.EN_LIGNE },
    { idSensor: 'c5', idStation: 's3', type: TypeCapteur.VENT, unite: 'km/h', statut: StatutStation.EN_LIGNE },
    { idSensor: 'c6', idStation: 's3', type: TypeCapteur.TEMPERATURE, unite: '°C', statut: StatutStation.EN_LIGNE },
    { idSensor: 'c7', idStation: 's4', type: TypeCapteur.PLUIE, unite: 'mm', statut: StatutStation.EN_LIGNE },
    { idSensor: 'c8', idStation: 's5', type: TypeCapteur.TEMPERATURE, unite: '°C', statut: StatutStation.HORS_LIGNE },
  ]);

  readonly measurements = new Collection<Measurement>('idMeasurement', [
    { idMeasurement: 'm1', idSensor: 'c1', valeur: 17.2, unite: '°C', timestamp: '2026-12-22T08:00' },
    { idMeasurement: 'm2', idSensor: 'c1', valeur: 18.4, unite: '°C', timestamp: '2026-12-22T09:00' },
    { idMeasurement: 'm3', idSensor: 'c2', valeur: 68, unite: '%', timestamp: '2026-12-22T09:00' },
    { idMeasurement: 'm4', idSensor: 'c3', valeur: 32, unite: 'km/h', timestamp: '2026-12-21T17:00' },
    { idMeasurement: 'm5', idSensor: 'c4', valeur: 1016, unite: 'hPa', timestamp: '2026-12-22T09:00' },
    { idMeasurement: 'm6', idSensor: 'c5', valeur: 48, unite: 'km/h', timestamp: '2026-12-22T09:00' },
    { idMeasurement: 'm7', idSensor: 'c6', valeur: 14.6, unite: '°C', timestamp: '2026-12-22T09:00' },
    { idMeasurement: 'm8', idSensor: 'c7', valeur: 12.5, unite: 'mm', timestamp: '2026-12-22T08:00' },
    { idMeasurement: 'm9', idSensor: 'c8', valeur: 19.8, unite: '°C', timestamp: '2026-12-20T16:00' },
  ]);

  readonly interventions = new Collection<MaintenanceIntervention>('idIntervention', [
    { idIntervention: 'i1', idStation: 's2', type: TypeIntervention.REMPLACEMENT, dateIntervention: '2026-12-22', description: 'Anémomètre défaillant', technicien: 'K. Trabelsi' },
  ]);

  sensorsOf(idStation: string): Sensor[] {
    return this.sensors.all().filter((s) => s.idStation === idStation);
  }

  measurementsOf(idSensor: string): Measurement[] {
    return this.measurements.all().filter((m) => m.idSensor === idSensor).sort((a, b) => b.timestamp.localeCompare(a.timestamp));
  }

  removeSensor(idSensor: string): void {
    this.measurements.removeWhere((m) => m.idSensor === idSensor);
    this.sensors.remove(idSensor);
  }

  removeStation(idStation: string): void {
    this.sensorsOf(idStation).forEach((s) => this.removeSensor(s.idSensor));
    this.interventions.removeWhere((i) => i.idStation === idStation);
    this.stations.remove(idStation);
  }
}
