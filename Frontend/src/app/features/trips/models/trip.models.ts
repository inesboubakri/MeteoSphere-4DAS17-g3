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
  BROUILLON = 'BROUILLON',
  PLANIFIE = 'PLANIFIE',
  EN_COURS = 'EN_COURS',
  TERMINE = 'TERMINE',
  ANNULE = 'ANNULE',
}

export enum StatutActivite {
  PLANIFIEE = 'PLANIFIEE',
  CONFIRMEE = 'CONFIRMEE',
  ANNULEE = 'ANNULEE',
  REMPLACEE = 'REMPLACEE',
}

export enum CategorieObjet {
  VETEMENTS = 'VETEMENTS',
  PROTECTION_SOLAIRE = 'PROTECTION_SOLAIRE',
  PLUIE = 'PLUIE',
  SANTE = 'SANTE',
  DOCUMENTS = 'DOCUMENTS',
  AUTRE = 'AUTRE',
}

export interface Destination {
  idDestination: string;
  nom: string;
  pays: string;
  latitude: number;
  longitude: number;
  type: TypeDestination;
  description: string;
}

export interface DestinationClimate {
  idClimate: string;
  idDestination: string;
  mois: number;
  temperatureMoyenne: number;
  pluieMoyenne: number;
  ensoleillement: number;
  scoreSaison: number;
}

export interface Trip {
  idTrip: string;
  userId: number;
  titre: string;
  dateDebut: string;
  dateFin: string;
  statut: StatutVoyage;
  nbVoyageurs: number;
  /** Calculé par le backend avec les prévisions ; absent tant que le voyage n'est pas évalué. */
  scoreMeteo: number | null;
}

export interface TripStop {
  idStop: string;
  idTrip: string;
  idDestination: string;
  arrivee: string;
  depart: string;
  ordre: number;
}

export interface Activity {
  idActivity: string;
  nom: string;
  type: TypeActivite;
  temperatureMinIdeale: number;
  temperatureMaxIdeale: number;
  ventMax: number;
  pluieMax: number;
}

export interface TripActivity {
  idTripActivity: string;
  idStop: string;
  idActivity: string;
  jour: string;
  heure: string;
  statut: StatutActivite;
  /** Activité de remplacement en cas de pluie. */
  alternativePluieId: string | null;
}

export interface PackingItem {
  idItem: string;
  idTrip: string;
  objet: string;
  categorie: CategorieObjet;
  raisonMeteo: string;
  coche: boolean;
}

/** Alerte météo d'un voyage, affichée dans la cloche. */
export interface TripAlert {
  id: string;
  tripId: string;
  titreVoyage: string;
  destination: string;
  typeAlerte: string;
  severite: string;
  message: string;
  date: string;
  lue: boolean;
}

/** Résultat de l'évaluation météo d'un voyage, avec les prévisions du microservice Prévisions. */
export interface TripEvaluation {
  scoreMeteo: number;
  alerteDeclenchee: boolean;
  niveauRisque: string;
  resume: string;
}
