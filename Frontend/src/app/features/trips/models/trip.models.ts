// Modèles du diagramme de classes « Voyages ».
// Les champs « xxxId » traduisent les associations du diagramme.

export enum TypeDestination {
  PLAGE = 'PLAGE',
  DESERT = 'DESERT',
  MONTAGNE = 'MONTAGNE',
  VILLE = 'VILLE',
}

export enum TypeActivite {
  INTERIEUR = 'INTERIEUR',
  EXTERIEUR = 'EXTERIEUR',
}

export enum StatutVoyage {
  PLANIFIE = 'PLANIFIE',
  EN_COURS = 'EN_COURS',
  TERMINE = 'TERMINE',
  ANNULE = 'ANNULE',
}

export interface Destination {
  idDestination: number;
  nom: string;
  pays: string;
  latitude: number;
  longitude: number;
  type: TypeDestination;
  description: string;
}

export interface DestinationClimate {
  idClimate: number;
  idDestination: number;
  mois: number;
  temperatureMoy: number;
  pluieMoy: number;
  ensoleillement: number;
  scoreSaison: number;
}

export interface Trip {
  idTrip: number;
  userId: number;
  titre: string;
  dateDebut: string;
  dateFin: string;
  statut: StatutVoyage;
  nbVoyageurs: number;
  scoreMeteo: number;
}

export interface TripStop {
  idStop: number;
  idTrip: number;
  idDestination: number;
  arrivee: string;
  depart: string;
  ordre: number;
}

export interface Activity {
  idActivity: number;
  nom: string;
  type: TypeActivite;
  tempIdeale: number;
  ventMax: number;
  pluieMax: number;
}

export interface TripActivity {
  idTripActivity: number;
  idStop: number;
  idActivity: number;
  jour: string;
  heure: string;
  statut: string;
  /** Activité de remplacement en cas de pluie. */
  alternativePluieId: number | null;
}

export interface PackingItem {
  idItem: number;
  idTrip: number;
  objet: string;
  categorie: string;
  raisonMeteo: string;
  coche: boolean;
}
