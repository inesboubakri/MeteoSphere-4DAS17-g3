import { Injectable } from '@angular/core';
import { Collection } from '../../../shared/data/collection';
import {
  AirReading, AirZone, HealthAdvice, IndiceQualiteAir, Pollutant, PollutionSource, ProfilSante, SensitivityCache,
  SourceReleve, TypeSourcePollution, TypeZone,
} from '../models/air.models';

/**
 * Données fictives en mémoire.
 * Futur gateway : http://localhost:8080/api/air/**
 */
@Injectable({ providedIn: 'root' })
export class AirService {
  readonly zones = new Collection<AirZone>('idZone', [
    { idZone: 1, nom: 'Tunis centre', latitude: 36.8, longitude: 10.18, type: TypeZone.RESIDENTIEL },
    { idZone: 2, nom: 'Gabès zone industrielle', latitude: 33.91, longitude: 10.1, type: TypeZone.INDUSTRIEL },
    { idZone: 3, nom: 'Sfax littoral', latitude: 34.73, longitude: 10.77, type: TypeZone.COTIER },
    { idZone: 4, nom: 'Sousse corniche', latitude: 35.83, longitude: 10.64, type: TypeZone.COTIER },
    { idZone: 5, nom: 'Bizerte cimenterie', latitude: 37.27, longitude: 9.87, type: TypeZone.INDUSTRIEL },
  ]);

  readonly sources = new Collection<PollutionSource>('idSource', [
    { idSource: 1, idZone: 2, nom: 'Complexe chimique', type: TypeSourcePollution.USINE, latitude: 33.92, longitude: 10.11, typeEmission: 'SO2' },
    { idSource: 2, idZone: 1, nom: 'Voie rapide', type: TypeSourcePollution.ROUTE, latitude: 36.82, longitude: 10.19, typeEmission: 'NO2' },
    { idSource: 3, idZone: 3, nom: 'Port commercial', type: TypeSourcePollution.PORT, latitude: 34.72, longitude: 10.76, typeEmission: 'PM2.5' },
    { idSource: 4, idZone: 5, nom: 'Cimenterie', type: TypeSourcePollution.USINE, latitude: 37.28, longitude: 9.85, typeEmission: 'PM2.5' },
  ]);

  readonly pollutants = new Collection<Pollutant>('idPollutant', [
    { idPollutant: 1, nom: 'Particules fines', symbole: 'PM2.5', unite: 'µg/m³', effetsSante: 'Irritation des voies respiratoires.', seuilAlerte: 35 },
    { idPollutant: 2, nom: 'Dioxyde de soufre', symbole: 'SO2', unite: 'µg/m³', effetsSante: 'Gêne respiratoire, crises d’asthme.', seuilAlerte: 125 },
  ]);

  readonly readings = new Collection<AirReading>('idReading', [
    { idReading: 1, idZone: 1, idPollutant: 1, concentration: 14, dateMesure: '2026-12-22T09:00', source: SourceReleve.API, indice: IndiceQualiteAir.BON },
    { idReading: 2, idZone: 2, idPollutant: 2, concentration: 150, dateMesure: '2026-12-22T09:00', source: SourceReleve.CAPTEUR, indice: IndiceQualiteAir.MAUVAIS },
    { idReading: 3, idZone: 3, idPollutant: 1, concentration: 28, dateMesure: '2026-12-22T08:00', source: SourceReleve.API, indice: IndiceQualiteAir.MOYEN },
    { idReading: 4, idZone: 1, idPollutant: 2, concentration: 22, dateMesure: '2026-12-22T08:00', source: SourceReleve.CAPTEUR, indice: IndiceQualiteAir.BON },
    { idReading: 5, idZone: 4, idPollutant: 1, concentration: 11, dateMesure: '2026-12-22T09:00', source: SourceReleve.API, indice: IndiceQualiteAir.BON },
    { idReading: 6, idZone: 5, idPollutant: 1, concentration: 62, dateMesure: '2026-12-22T09:00', source: SourceReleve.CAPTEUR, indice: IndiceQualiteAir.TRES_MAUVAIS },
  ]);

  readonly advices = new Collection<HealthAdvice>('idAdvice', [
    { idAdvice: 1, idPollutant: 2, niveau: IndiceQualiteAir.MAUVAIS, profil: ProfilSante.ASTHMATIQUE, message: 'Restez à l’intérieur et gardez votre traitement.' },
    { idAdvice: 2, idPollutant: 1, niveau: IndiceQualiteAir.MOYEN, profil: ProfilSante.ASTHMATIQUE, message: 'Évitez les efforts intenses en extérieur.' },
    { idAdvice: 3, idPollutant: 1, niveau: IndiceQualiteAir.BON, profil: ProfilSante.SPORTIF, message: 'Conditions idéales pour courir.' },
    { idAdvice: 4, idPollutant: 1, niveau: IndiceQualiteAir.TRES_MAUVAIS, profil: ProfilSante.ASTHMATIQUE, message: 'Évitez la zone et portez un masque filtrant.' },
    { idAdvice: 5, idPollutant: 2, niveau: IndiceQualiteAir.BON, profil: ProfilSante.ASTHMATIQUE, message: 'Vous pouvez aérer votre logement normalement.' },
  ]);

  readonly profiles = new Collection<SensitivityCache>('idCache', [
    { idCache: 1, userId: 2, profil: ProfilSante.ASTHMATIQUE, dateMiseAJour: '2026-12-01T10:00' },
    { idCache: 2, userId: 101, profil: ProfilSante.SPORTIF, dateMiseAJour: '2026-11-15T16:00' },
  ]);

  zoneName(id: number): string {
    return this.zones.find(id)?.nom ?? '—';
  }

  pollutantName(id: number): string {
    return this.pollutants.find(id)?.symbole ?? '—';
  }

  latestReading(idZone: number): AirReading | undefined {
    return this.readings.all().filter((r) => r.idZone === idZone).sort((a, b) => b.dateMesure.localeCompare(a.dateMesure))[0];
  }

  removeZone(idZone: number): void {
    this.sources.removeWhere((s) => s.idZone === idZone);
    this.readings.removeWhere((r) => r.idZone === idZone);
    this.zones.remove(idZone);
  }

  removePollutant(idPollutant: number): void {
    this.readings.removeWhere((r) => r.idPollutant === idPollutant);
    this.advices.removeWhere((a) => a.idPollutant === idPollutant);
    this.pollutants.remove(idPollutant);
  }
}
