// Modèles du diagramme de classes « Stations & IoT ».
export enum StatutStation { EN_LIGNE = 'EN_LIGNE', HORS_LIGNE = 'HORS_LIGNE', EN_MAINTENANCE = 'EN_MAINTENANCE' }
export enum TypeCapteur {
  TEMPERATURE = 'TEMPERATURE', HUMIDITE = 'HUMIDITE', VENT = 'VENT', PRESSION = 'PRESSION', PLUIE = 'PLUIE',
  PARTICULES_FINES = 'PARTICULES_FINES', SO2 = 'SO2', NO2 = 'NO2', CO = 'CO', CO2 = 'CO2',
}
/** Icône de chaque capteur (voir app-icon). */
export const CAPTEUR_ICONS: Record<TypeCapteur, string> = {
  TEMPERATURE: 'thermometer', HUMIDITE: 'drop', VENT: 'wind', PRESSION: 'gauge', PLUIE: 'cloud', PARTICULES_FINES: 'fog', SO2: 'fog', NO2: 'fog', CO: 'fog', CO2: 'fog',
};
export enum TypeIntervention { CALIBRATION = 'CALIBRATION', REMPLACEMENT = 'REMPLACEMENT', NETTOYAGE = 'NETTOYAGE' }

export interface Station {
  idStation: string;
  nom: string;
  latitude: number;
  longitude: number;
  zoneId: string;
  statut: StatutStation;
}

export interface Sensor {
  idSensor: string;
  idStation: string;
  type: TypeCapteur;
  unite: string;
  statut: StatutStation;
  /** Les mesures viennent du simulateur, pas d’un vrai capteur. */
  simule: boolean;
  /** Pourquoi le capteur est hors ligne. */
  panne?: string | null;
  derniereMesure?: string | null;
}

export interface Measurement {
  idMeasurement: string;
  idSensor: string;
  idStation: string;
  valeur: number;
  unite: string;
  timestamp: string;
}

/** Dernières 24 heures d’un capteur ; disponibilite : % des heures avec au moins une mesure. */
export interface SensorStats {
  idSensor: string;
  min: number | null;
  max: number | null;
  moyenne: number | null;
  nombre: number;
  disponibilite: number;
}

export interface MaintenanceIntervention {
  idIntervention: string;
  idStation: string;
  type: TypeIntervention;
  dateIntervention: string;
  description: string;
  technicien: string;
}
