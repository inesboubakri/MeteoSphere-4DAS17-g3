// Modèles du microservice Signalements & Vigilance.
export enum TypePhenomene {
  INONDATION = 'INONDATION', ORAGE = 'ORAGE', GRELE = 'GRELE', CANICULE = 'CANICULE', INCENDIE = 'INCENDIE',
  BROUILLARD = 'BROUILLARD', POLLUTION = 'POLLUTION', VENT_FORT = 'VENT_FORT',
}
/** Icône de chaque phénomène (voir app-icon). */
export const PHENOMENE_ICONS: Record<TypePhenomene, string> = {
  INONDATION: 'drop', ORAGE: 'bolt', GRELE: 'flake', CANICULE: 'sun', INCENDIE: 'fire', BROUILLARD: 'fog', POLLUTION: 'cloud', VENT_FORT: 'wind',
};
/** Dans cet ordre, le backend les note de 1 à 5. */
export enum Gravite { TRES_FAIBLE = 'TRES_FAIBLE', FAIBLE = 'FAIBLE', MODEREE = 'MODEREE', FORTE = 'FORTE', CRITIQUE = 'CRITIQUE' }
export enum StatutSignalement { EN_ATTENTE = 'EN_ATTENTE', VALIDE = 'VALIDE', REJETE = 'REJETE' }
export enum TypeVote { CONFIRME = 'CONFIRME', CONTESTE = 'CONTESTE' }
export enum NiveauVigilance { VERT = 'VERT', JAUNE = 'JAUNE', ORANGE = 'ORANGE', ROUGE = 'ROUGE' }
/** Couleurs des niveaux, définies dans styles.css. */
export const NIVEAU_COLORS: Record<NiveauVigilance, string> = { VERT: 'var(--green)', JAUNE: 'var(--yellow)', ORANGE: 'var(--orange)', ROUGE: 'var(--danger)' };
export enum TypeBadge { PREMIER_SIGNALEMENT = 'PREMIER_SIGNALEMENT', CONTRIBUTEUR_FIABLE = 'CONTRIBUTEUR_FIABLE', SENTINELLE = 'SENTINELLE' }

export interface Report {
  idReport: number;
  userId: number;
  type: TypePhenomene;
  gravite: Gravite;
  description: string;
  latitude: number | null;
  longitude: number | null;
  zoneId: string;
  dateCreation: string;
  statut: StatutSignalement;
  scoreFiabilite: number;
}

export interface ReportPhoto {
  idPhoto: number;
  idReport: number;
  url: string;
}

export interface Comment {
  idComment: number;
  idReport: number;
  userId: number;
  contenu: string;
  dateCreation: string;
}

export interface Vote {
  idVote: number;
  idReport: number;
  userId: number;
  valeur: TypeVote;
}

export interface Badge {
  idBadge: number;
  userId: number;
  type: TypeBadge;
  dateObtention: string;
}

export interface VigilanceZone {
  idVigilance: number;
  zoneId: string;
  typeRisque: TypePhenomene;
  indice: number;
  niveau: NiveauVigilance;
  dateMiseAJour: string;
  cause: string;
}

export interface OfficialBulletin {
  idBulletin: number;
  /** 0 : bulletin automatique, écrit après une alerte de Prévisions, Air & Santé ou d'une station. */
  meteorologueId: number;
  zoneId: string;
  typeRisque: TypePhenomene;
  message: string;
  niveau: NiveauVigilance;
  dateDebut: string;
  dateFin: string;
}

/** typeRisque vide : tous les risques de la zone. */
export interface NotificationSubscription {
  idSubscription: number;
  userId: number;
  zoneId: string;
  typeRisque: TypePhenomene | null;
}

export interface VigilanceNotification {
  id: number;
  envoyeLe: string;
  zone: string;
  titre: string;
  message: string;
  lue: boolean;
}
