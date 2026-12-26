// Modèles du diagramme de classes « Prévisions ».
export enum TypePrevision { HORAIRE = 'HORAIRE', JOURNALIERE = 'JOURNALIERE' }

export interface City {
  idCity: number;
  nom: string;
  pays: string;
  latitude: number;
  longitude: number;
  zoneId: string;
}

export interface ForecastModel {
  idModel: number;
  nom: string;
  version: string;
  description: string;
}

export interface WeatherCondition {
  idCondition: number;
  code: string;
  libelle: string;
  icone: string;
}

export interface Forecast {
  idForecast: number;
  idCity: number;
  idModel: number;
  idCondition: number;
  dateEmission: string;
  dateCible: string;
  typePrevision: TypePrevision;
  /** Valeur brute du modèle. */
  temperature: number;
  /** Calculée par le backend avec l'écart local de la ville. */
  temperatureCorrigee?: number;
  humidite: number;
  vitesseVent: number;
  pression: number;
  precipitation: number;
  /** En km, seulement pour les prévisions horaires importées. */
  visibilite?: number | null;
}

/** Détail du calcul d'une température à partir de plusieurs modèles. */
export interface Consensus {
  valeur: number;
  ecart: number | null;
  /** Faux quand l'écart entre les modèles dépasse le réglage du Config Server. */
  fiable: boolean;
  modeles: { modele: string; temperature: number; poids: number; erreurMoyenne: number | null }[];
}

export interface ForecastAccuracy {
  idAccuracy: number;
  idModel: number;
  dateEvaluation: string;
  cityId: number;
  erreurMoyenne: number;
  tauxPrecision: number;
}

/** Table « forecast_corrections » : écart local entre température mesurée et prévue (absente du diagramme de classes). */
export interface ForecastCorrection {
  idCorrection: number;
  cityId: number;
  ecartTemperature: number;
}
