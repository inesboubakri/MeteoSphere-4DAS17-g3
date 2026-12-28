// Modèles du diagramme de classes « Refuges & Entraide ».
// Les champs « idXxx » traduisent les associations du diagramme.

export enum CategorieStock { EAU = 'EAU', NOURRITURE = 'NOURRITURE', COUVERTURE = 'COUVERTURE', MEDICAMENT = 'MEDICAMENT' }
/** Icône de chaque réserve (voir app-icon). */
export const STOCK_ICONS: Record<CategorieStock, string> = { EAU: 'drop', NOURRITURE: 'food', COUVERTURE: 'blanket', MEDICAMENT: 'pill' };
export enum TypeAide { EVACUATION = 'EVACUATION', SOINS = 'SOINS', NOURRITURE = 'NOURRITURE', HEBERGEMENT = 'HEBERGEMENT' }
/** Icône de chaque type d'aide (voir app-icon). */
export const AIDE_ICONS: Record<TypeAide, string> = { EVACUATION: 'arrow', SOINS: 'pill', NOURRITURE: 'food', HEBERGEMENT: 'home' };
export enum Urgence { FAIBLE = 'FAIBLE', MOYENNE = 'MOYENNE', CRITIQUE = 'CRITIQUE' }
export enum StatutAide { EN_ATTENTE = 'EN_ATTENTE', AFFECTEE = 'AFFECTEE', RESOLUE = 'RESOLUE', ANNULEE = 'ANNULEE' }
export enum StatutMission { PROPOSEE = 'PROPOSEE', ACCEPTEE = 'ACCEPTEE', TERMINEE = 'TERMINEE', ANNULEE = 'ANNULEE' }

export interface Shelter {
  idShelter: number;
  nom: string;
  latitude: number;
  longitude: number;
  zoneId: string;
  capacite: number;
  placesLibres: number;
  ouvert: boolean;
}

export interface Supply {
  idSupply: number;
  idShelter: number;
  nom: string;
  categorie: CategorieStock;
  quantite: number;
  unite: string;
}

export interface HelpRequest {
  idRequest: number;
  userId: number;
  idShelter: number | null;
  zoneId: string;
  latitude: number;
  longitude: number;
  typeAide: TypeAide;
  urgence: Urgence;
  statut: StatutAide;
  dateCreation: string;
}

export interface Volunteer {
  idVolunteer: number;
  userId: number;
  zoneId: string;
  competences: string;
  vehicule: boolean;
  disponible: boolean;
  valide: boolean;
}

export interface Mission {
  idMission: number;
  idRequest: number;
  idVolunteer: number;
  statut: StatutMission;
  dateAffectation: string;
  dateFin: string | null;
  /** Ce que le volontaire doit savoir pour aider, sans l’identité du demandeur. */
  demande: Pick<HelpRequest, 'typeAide' | 'urgence' | 'zoneId' | 'latitude' | 'longitude'>;
}
