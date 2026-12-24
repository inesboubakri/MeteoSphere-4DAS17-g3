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
  id: number;
  nom: string;
  latitude: number;
  longitude: number;
  type: TypeZone;
}

export interface PollutionSource {
  id: number;
  zoneId: number;
  pollutantIds?: number[];
  nom: string;
  type: TypeSourcePollution;
  latitude: number;
  longitude: number;
  typeEmission: string;
}

export interface Pollutant {
  id: number;
  nom: string;
  symbole: string;
  unite: string;
  effetsSante: string;
  seuilAlerte: number;
}

export interface AirReading {
  id: number;
  zoneId: number;
  pollutantId: number;
  concentration: number;
  dateMesure: string;
  source: SourceReleve;
  indice: IndiceQualiteAir;
}

export interface HealthAdvice {
  id: number;
  pollutantId: number;
  niveau: IndiceQualiteAir;
  profil: ProfilSante;
  message: string;
}

export interface SensitivityCache {
  id: number;
  userId: number;
  profil: ProfilSante;
  dateMiseAJour: string;
}

export interface StatistiqueProfil {
  profil: ProfilSante;
  nombrePersonnes: number;
}

/** Conseils calculés par le backend selon le profil et les derniers relevés de la zone. */
export interface ConseilPersonnalise {
  pollutantId: number;
  pollutantSymbole: string;
  concentration: number;
  niveau: IndiceQualiteAir;
  polluantSurveille: boolean;
  messages: string[];
}

/** Zone et prévision de vent (lue par Air & Santé dans le microservice Prévisions). */
export interface ZoneVent {
  id: number;
  nom: string;
  prevision: { datePrevision: string; vitesseVent: number; city: { nom: string } } | null;
}
