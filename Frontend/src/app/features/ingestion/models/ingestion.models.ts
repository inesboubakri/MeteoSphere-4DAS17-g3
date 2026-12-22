// Modèles du diagramme de classes « Ingestion ».
export enum StatutJob { EN_COURS = 'EN_COURS', SUCCES = 'SUCCES', ECHEC = 'ECHEC' }

export interface Provider {
  idProvider: string;
  nom: string;
  urlBase: string;
  frequenceSecondes: number;
  actif: boolean;
}

export interface MonitoredZone {
  idZone: string;
  nom: string;
  latitude: number;
  longitude: number;
  actif: boolean;
}

export interface IngestionJob {
  idJob: string;
  idProvider: string;
  dateDebut: string;
  dateFin: string | null;
  statut: StatutJob;
  nbObservations: number;
}

export interface RawObservation {
  idObservation: string;
  idJob: string;
  zoneId: string;
  payload: string;
  dateReception: string;
}

export interface IngestionError {
  idError: string;
  idJob: string;
  message: string;
  codeHttp: number;
  dateErreur: string;
  /** TODO : absent du diagramme, nécessaire pour « marquer traité ». */
  traite: boolean;
}
