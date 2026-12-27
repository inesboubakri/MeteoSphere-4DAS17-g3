// Modèles du diagramme de classes « Signalements & Vigilance ».
export enum TypePhenomene {
  INONDATION = 'INONDATION', ORAGE_VIOLENT = 'ORAGE_VIOLENT', GRELE = 'GRELE', CANICULE = 'CANICULE', INCENDIE = 'INCENDIE',
  BROUILLARD_DENSE = 'BROUILLARD_DENSE', POLLUTION_VISIBLE = 'POLLUTION_VISIBLE', VENT_FORT = 'VENT_FORT',
}
export enum Gravite { FAIBLE = 'FAIBLE', MODEREE = 'MODEREE', FORTE = 'FORTE', CRITIQUE = 'CRITIQUE' }
export enum StatutSignalement { EN_ATTENTE = 'EN_ATTENTE', VALIDE = 'VALIDE', REJETE = 'REJETE', RESOLU = 'RESOLU' }
export enum TypeVote { CONFIRME = 'CONFIRME', CONTESTE = 'CONTESTE' }
export enum NiveauVigilance { VERT = 'VERT', JAUNE = 'JAUNE', ORANGE = 'ORANGE', ROUGE = 'ROUGE' }
export enum CanalNotification { EMAIL = 'EMAIL', IN_APP = 'IN_APP' }

export interface Report {
  idReport: number;
  userId: number;
  type: TypePhenomene;
  gravite: Gravite;
  description: string;
  latitude: number;
  longitude: number;
  zoneId: string;
  dateCreation: string;
  statut: StatutSignalement;
  scoreFiabilite: number;
}

export interface ReportPhoto {
  idPhoto: number;
  idReport: number;
  url: string;
  dateUpload: string;
}

export interface Comment {
  idComment: number;
  idReport: number;
  userId: number;
  idCommentParent: number | null;
  contenu: string;
  dateCreation: string;
}

export interface Vote {
  idVote: number;
  idReport: number;
  userId: number;
  valeur: TypeVote;
  dateVote: string;
}

export interface Badge {
  idBadge: number;
  userId: number;
  nom: string;
  description: string;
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
  idVigilance: number;
  meteorologueId: number;
  titre: string;
  message: string;
  niveau: NiveauVigilance;
  dateDebut: string;
  dateFin: string;
}

export interface NotificationSubscription {
  idSubscription: number;
  userId: number;
  zoneId: string;
  typeRisque: TypePhenomene;
  canal: CanalNotification;
}
