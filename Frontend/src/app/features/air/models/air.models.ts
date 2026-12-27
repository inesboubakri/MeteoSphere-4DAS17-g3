// Modèles du diagramme de classes « Air & Santé ».
export enum TypeZone { RESIDENTIEL = 'RESIDENTIEL', INDUSTRIEL = 'INDUSTRIEL', COTIER = 'COTIER' }
export enum TypeSourcePollution { USINE = 'USINE', CENTRALE = 'CENTRALE', ROUTE = 'ROUTE', PORT = 'PORT', DECHARGE = 'DECHARGE' }
export enum SourceReleve { CAPTEUR = 'CAPTEUR', API = 'API' }
export enum IndiceQualiteAir { BON = 'BON', MOYEN = 'MOYEN', MAUVAIS = 'MAUVAIS', TRES_MAUVAIS = 'TRES_MAUVAIS', DANGEREUX = 'DANGEREUX' }
export enum ProfilSante {
  ADULTE_SAIN = 'ADULTE_SAIN', ASTHMATIQUE = 'ASTHMATIQUE', ENFANT = 'ENFANT',
  PERSONNE_AGEE = 'PERSONNE_AGEE', SPORTIF = 'SPORTIF',
}

export interface AirZone {
  idZone: number;
  nom: string;
  latitude: number;
  longitude: number;
  type: TypeZone;
}

export interface PollutionSource {
  idSource: number;
  idZone: number;
  nom: string;
  type: TypeSourcePollution;
  latitude: number;
  longitude: number;
  typeEmission: string;
}

export interface Pollutant {
  idPollutant: number;
  nom: string;
  symbole: string;
  unite: string;
  effetsSante: string;
  seuilAlerte: number;
}

export interface AirReading {
  idReading: number;
  idZone: number;
  idPollutant: number;
  concentration: number;
  dateMesure: string;
  source: SourceReleve;
  indice: IndiceQualiteAir;
}

export interface HealthAdvice {
  idAdvice: number;
  idPollutant: number;
  niveau: IndiceQualiteAir;
  profil: ProfilSante;
  message: string;
}

export interface SensitivityCache {
  idCache: number;
  userId: number;
  profil: ProfilSante;
  dateMiseAJour: string;
}
