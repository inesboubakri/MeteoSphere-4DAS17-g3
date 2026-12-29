import { toLabel } from '../../../shared/models/table-config';

// Modèles du diagramme de classes « Air & Santé ».
export enum TypeZone { RESIDENTIEL = 'RESIDENTIEL', INDUSTRIEL = 'INDUSTRIEL', COTIER = 'COTIER' }
export enum OrigineZone { GOUVERNORAT = 'GOUVERNORAT', ADMIN = 'ADMIN', UTILISATEUR = 'UTILISATEUR' }
export enum TypeSourcePollution { USINE = 'USINE', CENTRALE = 'CENTRALE', ROUTE = 'ROUTE', PORT = 'PORT', DECHARGE = 'DECHARGE' }
export enum SourceReleve { CAPTEUR = 'CAPTEUR', API = 'API' }
export enum IndiceQualiteAir { BON = 'BON', MOYEN = 'MOYEN', MAUVAIS = 'MAUVAIS', TRES_MAUVAIS = 'TRES_MAUVAIS', DANGEREUX = 'DANGEREUX' }
export enum ProfilSante {
  ADULTE_SAIN = 'ADULTE_SAIN', ASTHMATIQUE = 'ASTHMATIQUE', ENFANT = 'ENFANT',
  PERSONNE_AGEE = 'PERSONNE_AGEE', SPORTIF = 'SPORTIF',
}

export enum SituationSante { FEMME_ENCEINTE = 'FEMME_ENCEINTE', MALADIE_CARDIAQUE = 'MALADIE_CARDIAQUE', TRAVAIL_DEHORS = 'TRAVAIL_DEHORS' }

/** À qui s'adresse un conseil. Tout vide : à tout le monde. */
export interface PublicConseil {
  profil: ProfilSante | null;
  situation: SituationSante | null;
  ageMin: number | null;
  ageMax: number | null;
}

/** Raisons d'un conseil : « Asthmatique », « 65 ans et plus »… Vide : conseil général. */
export function raisons(conseil: PublicConseil, polluant?: string | null): string[] {
  const { profil, situation, ageMin, ageMax } = conseil;
  const age = ageMin === null && ageMax === null ? '' : ageMax === null || ageMax >= 120 ? `${ageMin} ans et plus` : `${ageMin ?? 0} à ${ageMax} ans`;
  return [profil && toLabel(profil), situation && toLabel(situation), age, polluant].filter((r): r is string => !!r);
}

export interface AirZone {
  id: number;
  nom: string;
  latitude: number;
  longitude: number;
  type: TypeZone;
  origine: OrigineZone;
}

export interface PollutionSource {
  id: number;
  /** null quand la source a été désaffectée de sa zone. */
  zoneId: number | null;
  pollutantIds: number[];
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
  zoneNom: string;
  pollutantSymbole: string;
  pollutantUnite: string;
  seuilDepasse: boolean;
}

/** Qualité actuelle d'une zone : celle de son pire polluant (calculée par le backend). */
export interface ZoneQualite {
  zoneId: number;
  nomZone: string;
  indice: IndiceQualiteAir;
  polluant: string;
  concentration: number;
  unite: string;
  dateMesure: string;
  /** Mesure trop vieille pour décrire l'air actuel. */
  ancienne: boolean;
}

/** Couleurs de la carte, définies dans styles.css. */
export const COULEURS_INDICE: Record<IndiceQualiteAir, string> = {
  BON: 'var(--green)', MOYEN: 'var(--yellow)', MAUVAIS: 'var(--orange)', TRES_MAUVAIS: 'var(--danger)', DANGEREUX: 'var(--purple)',
};
export const ICONES_SOURCE: Record<TypeSourcePollution, string> = { USINE: '🏭', CENTRALE: '⚡', ROUTE: '🛣️', PORT: '⚓', DECHARGE: '🗑️' };

/** Source sur la carte : point orange si elle est confirmée, gris sinon. */
export const sourceMarker = (s: SourceAffichee) => ({
  latitude: s.latitude, longitude: s.longitude, text: ICONES_SOURCE[s.type],
  color: s.confirmee ? 'var(--orange)' : '#a9b8cd', label: `${s.nom} (${s.confirmee ? 'confirmée' : 'non confirmée'})`,
});

/** Conseils pour le niveau actuel seulement. */
export interface ConseilDuJour {
  profil: ProfilSante;
  profilDefini: boolean;
  age: number | null;
  niveau: IndiceQualiteAir | null;
  polluant: string | null;
  messages: (PublicConseil & { texte: string; source: string | null; polluant: string | null })[];
}

/** Endroit cliqué sur la carte ; nom absent en mer. */
export interface PointAir {
  nom: string | null;
  latitude: number;
  longitude: number;
  indice: IndiceQualiteAir | null;
  polluant: string | null;
  dateMesure: string | null;
  mesures: { polluant: string; concentration: number; unite: string; indice: IndiceQualiteAir }[];
  conseil: ConseilDuJour;
}

/** Source possible trouvée dans OpenStreetMap. */
export interface SourceProche {
  osmId: string;
  nom: string;
  type: TypeSourcePollution;
  latitude: number;
  longitude: number;
  distanceKm: number;
  pollutantIds: number[];
  masquee: boolean;
}

/** Vrai lieu proposé pendant la saisie. */
export interface Lieu {
  nom: string;
  region: string | null;
  pays: string | null;
  latitude: number;
  longitude: number;
}

/** Contrôle d'une zone par le backend ; lieu vide si les cartes ne répondent pas. */
export interface VerificationZone {
  erreurs: Record<string, string>;
  lieu: string | null;
}

/** Source affichée à l'utilisateur, confirmée par l'administrateur ou seulement trouvée sur la carte. */
export interface SourceAffichee {
  cle: string;
  nom: string;
  type: TypeSourcePollution;
  latitude: number;
  longitude: number;
  pollutantIds: number[];
  confirmee: boolean;
  /** Distance ou nom de la zone. */
  lieu: string;
}

export interface Abonnement {
  zoneId: number;
  nomZone: string;
  email: string;
  enAlerte: boolean;
}

export interface NotificationAir {
  id: number;
  zoneId: number;
  nomZone: string;
  type: 'DEBUT' | 'FIN';
  niveau: IndiceQualiteAir;
  polluant: string;
  date: string;
  lue: boolean;
}

/** Suivi des emails, pour l'administrateur. */
export interface AlerteEnvoyee {
  id: number;
  email: string;
  nomZone: string;
  type: 'DEBUT' | 'FIN';
  statut: 'EN_ATTENTE' | 'ENVOYE' | 'ECHEC' | 'ANNULE';
  tentatives: number;
  erreur: string | null;
  dateCreation: string;
}

/** Résumé d'un polluant dans une zone sur une période (JPQL). */
export interface SyntheseZone {
  zoneId: number;
  nomZone: string;
  pollutantId: number;
  symbole: string;
  unite: string;
  seuilAlerte: number;
  moyenne: number;
  maximum: number;
  nombreReleves: number;
  /** Niveau de la moyenne, pour un adulte sain. */
  indice: IndiceQualiteAir | null;
}

export interface HealthAdvice extends PublicConseil {
  id: number;
  /** null : valable pour tous les polluants. */
  pollutantId: number | null;
  niveau: IndiceQualiteAir;
  message: string;
  source: string | null;
}

export enum StatutConseil {
  A_VERIFIER = 'A_VERIFIER',
  VERIFIE = 'VERIFIE',
  MASQUE = 'MASQUE',
}

/** Conseil lu dans une API de santé publique, traduit automatiquement puis vérifié par l'administrateur. */
export interface ConseilOfficiel {
  id: number;
  profil: ProfilSante | null;
  situation: SituationSante | null;
  texteOriginal: string;
  texte: string;
  statut: StatutConseil;
  source: string;
  url: string;
  dateImport: string;
}

export enum UniteFrequence {
  MINUTES = 'MINUTES',
  HEURES = 'HEURES',
  JOURS = 'JOURS',
}

/** Tâche automatique du backend et sa fréquence. */
export interface TachePlanifiee {
  nom: string;
  titre: string;
  description: string;
  /** Intervalle le plus court accepté. */
  minimumMinutes: number;
  intervalle: number;
  unite: UniteFrequence;
  /** HH:mm, seulement pour une fréquence en jours. */
  heure: string | null;
  active: boolean;
  prochaineExecution: string | null;
  derniereExecution: string | null;
  dernierResultat: string | null;
  derniereReussie: boolean | null;
}

export interface SensitivityCache {
  id: number;
  userId: number;
  profil: ProfilSante;
  /** null pour un profil créé avant l'ajout de l'âge. */
  age: number | null;
  situations: SituationSante[];
  dateMiseAJour: string;
  /** Polluants que l'utilisateur surveille. */
  pollutantIds: number[];
}

export interface StatistiqueProfil {
  profil: ProfilSante;
  nombrePersonnes: number;
}

/** Zone, vent prévu (lu par Air & Santé dans Prévisions) et vent mesuré (reçu d'Ingestion par RabbitMQ). */
export interface ZoneVent {
  id: number;
  nom: string;
  prevision: { datePrevision: string; vitesseVent: number; city: { nom: string } } | null;
  mesure: { vitesseVent: number; date: string } | null;
}
