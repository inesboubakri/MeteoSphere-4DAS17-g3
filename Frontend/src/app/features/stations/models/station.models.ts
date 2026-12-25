// Modèles du diagramme de classes « Stations & IoT ».
export enum StatutStation { EN_LIGNE = 'EN_LIGNE', HORS_LIGNE = 'HORS_LIGNE', EN_MAINTENANCE = 'EN_MAINTENANCE' }
export enum TypeCapteur {
  TEMPERATURE = 'TEMPERATURE', HUMIDITE = 'HUMIDITE', VENT = 'VENT', PRESSION = 'PRESSION', PLUIE = 'PLUIE',
  PARTICULES_FINES = 'PARTICULES_FINES', SO2 = 'SO2', NO2 = 'NO2', CO = 'CO', CO2 = 'CO2',
}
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
}

export interface Measurement {
  idMeasurement: string;
  idSensor: string;
  valeur: number;
  unite: string;
  timestamp: string;
}

export interface MaintenanceIntervention {
  idIntervention: string;
  idStation: string;
  type: TypeIntervention;
  dateIntervention: string;
  description: string;
  technicien: string;
}
