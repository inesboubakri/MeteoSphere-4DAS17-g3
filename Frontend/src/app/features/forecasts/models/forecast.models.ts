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
  temperature: number;
  humidite: number;
  vitesseVent: number;
  pression: number;
  precipitation: number;
}

export interface ForecastAccuracy {
  idAccuracy: number;
  idModel: number;
  dateEvaluation: string;
  cityId: number;
  erreurMoyenne: number;
  tauxPrecision: number;
}

/**
 * TODO : « forecast_corrections » figure dans le tableau des droits mais n'a pas de
 * classe dans le diagramme. Modèle provisoire à valider avec l'équipe.
 */
export interface ForecastCorrection {
  idCorrection: number;
  cityId: number;
  ecartTemperature: number;
}
