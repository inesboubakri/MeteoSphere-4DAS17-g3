import { Injectable } from '@angular/core';
import { Collection } from '../../../shared/data/collection';
import {
  Activity, Destination, DestinationClimate, PackingItem, StatutVoyage, Trip, TripActivity, TripStop,
  TypeActivite, TypeDestination,
} from '../models/trip.models';

/**
 * Données fictives en mémoire.
 * Futur gateway : http://localhost:8080/api/trips/** et http://localhost:8080/api/destinations/**
 */
@Injectable({ providedIn: 'root' })
export class TripsService {
  readonly destinations = new Collection<Destination>('idDestination', [
    { idDestination: 1, nom: 'Djerba', pays: 'Tunisie', latitude: 33.81, longitude: 10.85, type: TypeDestination.PLAGE, description: 'Plages et douceur une grande partie de l’année.' },
    { idDestination: 2, nom: 'Douz', pays: 'Tunisie', latitude: 33.45, longitude: 9.02, type: TypeDestination.DESERT, description: 'La porte du Sahara.' },
    { idDestination: 3, nom: 'Aïn Draham', pays: 'Tunisie', latitude: 36.78, longitude: 8.69, type: TypeDestination.MONTAGNE, description: 'Forêts de chênes et air frais.' },
    { idDestination: 4, nom: 'Sidi Bou Saïd', pays: 'Tunisie', latitude: 36.87, longitude: 10.34, type: TypeDestination.VILLE, description: 'Village bleu et blanc face à la mer.' },
    { idDestination: 5, nom: 'Tozeur', pays: 'Tunisie', latitude: 33.92, longitude: 8.13, type: TypeDestination.DESERT, description: 'Palmeraies, oasis de montagne et dunes.' },
    { idDestination: 6, nom: 'Tabarka', pays: 'Tunisie', latitude: 36.95, longitude: 8.76, type: TypeDestination.PLAGE, description: 'Côte rocheuse, corail et plongée.' },
  ]);

  readonly climates = new Collection<DestinationClimate>('idClimate', [
    { idClimate: 1, idDestination: 1, mois: 1, temperatureMoy: 13.5, pluieMoy: 30, ensoleillement: 6, scoreSaison: 55 },
    { idClimate: 2, idDestination: 1, mois: 7, temperatureMoy: 28.5, pluieMoy: 1, ensoleillement: 11, scoreSaison: 85 },
    { idClimate: 3, idDestination: 2, mois: 12, temperatureMoy: 13, pluieMoy: 10, ensoleillement: 7, scoreSaison: 80 },
    { idClimate: 4, idDestination: 3, mois: 5, temperatureMoy: 17, pluieMoy: 60, ensoleillement: 8, scoreSaison: 75 },
    { idClimate: 5, idDestination: 4, mois: 4, temperatureMoy: 18, pluieMoy: 35, ensoleillement: 8, scoreSaison: 82 },
    { idClimate: 6, idDestination: 5, mois: 11, temperatureMoy: 19, pluieMoy: 8, ensoleillement: 8, scoreSaison: 90 },
    { idClimate: 7, idDestination: 6, mois: 8, temperatureMoy: 27, pluieMoy: 6, ensoleillement: 11, scoreSaison: 88 },
  ]);

  readonly trips = new Collection<Trip>('idTrip', [
    { idTrip: 1, userId: 2, titre: 'Hiver au désert', dateDebut: '2026-12-27', dateFin: '2027-01-02', statut: StatutVoyage.PLANIFIE, nbVoyageurs: 3, scoreMeteo: 82 },
    { idTrip: 2, userId: 2, titre: 'Week-end à Djerba', dateDebut: '2026-10-09', dateFin: '2026-10-11', statut: StatutVoyage.TERMINE, nbVoyageurs: 2, scoreMeteo: 74 },
    { idTrip: 3, userId: 1, titre: 'Randonnée en Kroumirie', dateDebut: '2027-04-03', dateFin: '2027-04-05', statut: StatutVoyage.PLANIFIE, nbVoyageurs: 4, scoreMeteo: 68 },
    { idTrip: 4, userId: 2, titre: 'Printemps à Sidi Bou Saïd', dateDebut: '2027-04-16', dateFin: '2027-04-19', statut: StatutVoyage.PLANIFIE, nbVoyageurs: 2, scoreMeteo: 88 },
    { idTrip: 5, userId: 2, titre: 'Été à Tabarka', dateDebut: '2027-08-02', dateFin: '2027-08-08', statut: StatutVoyage.PLANIFIE, nbVoyageurs: 5, scoreMeteo: 91 },
  ]);

  readonly stops = new Collection<TripStop>('idStop', [
    { idStop: 1, idTrip: 1, idDestination: 2, arrivee: '2026-12-27', depart: '2026-12-30', ordre: 1 },
    { idStop: 2, idTrip: 1, idDestination: 1, arrivee: '2026-12-30', depart: '2027-01-02', ordre: 2 },
    { idStop: 3, idTrip: 2, idDestination: 1, arrivee: '2026-10-09', depart: '2026-10-11', ordre: 1 },
    { idStop: 4, idTrip: 3, idDestination: 3, arrivee: '2027-04-03', depart: '2027-04-05', ordre: 1 },
    { idStop: 5, idTrip: 4, idDestination: 4, arrivee: '2027-04-16', depart: '2027-04-19', ordre: 1 },
    { idStop: 6, idTrip: 5, idDestination: 6, arrivee: '2027-08-02', depart: '2027-08-08', ordre: 1 },
  ]);

  readonly activities = new Collection<Activity>('idActivity', [
    { idActivity: 1, nom: 'Balade à dos de dromadaire', type: TypeActivite.EXTERIEUR, tempIdeale: 20, ventMax: 30, pluieMax: 1 },
    { idActivity: 2, nom: 'Visite de musée', type: TypeActivite.INTERIEUR, tempIdeale: 22, ventMax: 100, pluieMax: 100 },
    { idActivity: 3, nom: 'Randonnée en forêt', type: TypeActivite.EXTERIEUR, tempIdeale: 18, ventMax: 35, pluieMax: 2 },
    { idActivity: 4, nom: 'Plongée', type: TypeActivite.EXTERIEUR, tempIdeale: 26, ventMax: 20, pluieMax: 1 },
    { idActivity: 5, nom: 'Hammam traditionnel', type: TypeActivite.INTERIEUR, tempIdeale: 20, ventMax: 100, pluieMax: 100 },
  ]);

  readonly tripActivities = new Collection<TripActivity>('idTripActivity', [
    { idTripActivity: 1, idStop: 1, idActivity: 1, jour: '2026-12-28', heure: '10:00', statut: 'Prévue', alternativePluieId: 2 },
    { idTripActivity: 2, idStop: 2, idActivity: 2, jour: '2026-12-31', heure: '15:00', statut: 'Prévue', alternativePluieId: null },
    { idTripActivity: 3, idStop: 1, idActivity: 5, jour: '2026-12-29', heure: '17:00', statut: 'Réservée', alternativePluieId: null },
    { idTripActivity: 4, idStop: 2, idActivity: 3, jour: '2027-01-01', heure: '09:30', statut: 'Prévue', alternativePluieId: 2 },
    { idTripActivity: 5, idStop: 5, idActivity: 2, jour: '2027-04-17', heure: '11:00', statut: 'Prévue', alternativePluieId: null },
    { idTripActivity: 6, idStop: 6, idActivity: 4, jour: '2027-08-03', heure: '08:30', statut: 'Réservée', alternativePluieId: 2 },
  ]);

  readonly packingItems = new Collection<PackingItem>('idItem', [
    { idItem: 1, idTrip: 1, objet: 'Veste chaude', categorie: 'Vêtements', raisonMeteo: 'Nuits froides au désert', coche: true },
    { idItem: 2, idTrip: 1, objet: 'Crème solaire', categorie: 'Santé', raisonMeteo: 'Fort ensoleillement', coche: false },
    { idItem: 3, idTrip: 1, objet: 'Chaussures de marche', categorie: 'Vêtements', raisonMeteo: 'Sable et terrain irrégulier', coche: true },
    { idItem: 4, idTrip: 1, objet: 'Gourde', categorie: 'Équipement', raisonMeteo: 'Air très sec', coche: false },
    { idItem: 5, idTrip: 1, objet: 'Parapluie', categorie: 'Équipement', raisonMeteo: 'Averses possibles à Djerba', coche: false },
    { idItem: 6, idTrip: 4, objet: 'Lunettes de soleil', categorie: 'Accessoires', raisonMeteo: 'Ciel dégagé', coche: false },
  ]);

  destinationName(id: number): string {
    return this.destinations.find(id)?.nom ?? '—';
  }

  activityName(id: number | null): string {
    return this.activities.find(id)?.nom ?? '—';
  }

  stopsOf(idTrip: number): TripStop[] {
    return this.stops.all().filter((s) => s.idTrip === idTrip).sort((a, b) => a.ordre - b.ordre);
  }

  activitiesOf(idStop: number): TripActivity[] {
    return this.tripActivities.all().filter((a) => a.idStop === idStop);
  }

  packingOf(idTrip: number): PackingItem[] {
    return this.packingItems.all().filter((p) => p.idTrip === idTrip);
  }

  // Les suppressions retirent aussi les éléments liés.

  removeStop(idStop: number): void {
    this.tripActivities.removeWhere((a) => a.idStop === idStop);
    this.stops.remove(idStop);
  }

  removeTrip(idTrip: number): void {
    this.stopsOf(idTrip).forEach((stop) => this.removeStop(stop.idStop));
    this.packingItems.removeWhere((p) => p.idTrip === idTrip);
    this.trips.remove(idTrip);
  }

  removeDestination(idDestination: number): void {
    this.stops.all().filter((s) => s.idDestination === idDestination).forEach((s) => this.removeStop(s.idStop));
    this.climates.removeWhere((c) => c.idDestination === idDestination);
    this.destinations.remove(idDestination);
  }

  removeActivity(idActivity: number): void {
    this.tripActivities.removeWhere((a) => a.idActivity === idActivity);
    this.tripActivities
      .all()
      .filter((a) => a.alternativePluieId === idActivity)
      .forEach((a) => this.tripActivities.update(a.idTripActivity, { alternativePluieId: null }));
    this.activities.remove(idActivity);
  }
}
