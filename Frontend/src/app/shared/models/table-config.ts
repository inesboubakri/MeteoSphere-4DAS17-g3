/** Une ligne de tableau : n'importe quel modèle. */
// eslint-disable-next-line @typescript-eslint/no-explicit-any
export type Row = Record<string, any>;

export interface Option {
  value: unknown;
  label: string;
}

export interface FieldConfig {
  key: string;
  label: string;
  type: 'text' | 'textarea' | 'number' | 'date' | 'datetime-local' | 'time' | 'select' | 'checkbox' | 'checklist';
  options?: Option[];
  /** Texte du choix vide d'une liste (par défaut « — Choisir — »). */
  emptyLabel?: string;
  hint?: string;
  required?: boolean;
  /** Champ obligatoire seulement dans certains cas. */
  requiredIf?: (form: Row) => boolean;
  min?: number;
  max?: number;
  integer?: boolean;
  minLength?: number;
  maxLength?: number;
  pattern?: { regex: RegExp; message: string };
  /** Règle propre au champ : renvoie le message d'erreur, ou rien. form : valeurs saisies ; row : ligne modifiée. */
  check?: (value: any, form: Row, row?: Row) => string | null | undefined; // eslint-disable-line @typescript-eslint/no-explicit-any
  /** Nom d'un autre champ date : la valeur ne doit pas être avant lui. */
  notBefore?: string;
}

export interface Column {
  key: string;
  label: string;
  type?: 'text' | 'badge' | 'date' | 'datetime' | 'bool';
  /** Valeur calculée (par exemple le nom lié à un identifiant). */
  value?: (row: Row) => unknown;
}

export interface RowAction {
  label: string;
  show?: (row: Row) => boolean;
  run: (row: Row) => void;
}

/**
 * Description d'un tableau. Un bouton n'apparaît que si la fonction
 * correspondante (create, update, remove) est fournie : c'est ainsi
 * qu'on respecte les droits de chaque rôle.
 */
export interface TableConfig {
  key: string;
  title: string;
  idKey: string;
  columns: Column[];
  rows: () => Row[];
  fields?: FieldConfig[];
  /** Champs du formulaire d'ajout, s'ils sont différents de ceux de la modification. */
  createFields?: FieldConfig[];
  /** Libellé du bouton « + Ajouter » (par exemple « Affecter »). */
  createLabel?: string;
  /** Si un Observable est renvoyé, il garde le formulaire ouvert jusqu'à la réponse du backend. */
  create?: (value: Row) => unknown;
  update?: (row: Row, value: Row) => unknown;
  /** Libellé du bouton « Modifier » (par exemple « Corriger »). */
  updateLabel?: string;
  remove?: (row: Row) => void;
  /** Libellé du bouton « Supprimer » (par exemple « Désaffecter »). */
  removeLabel?: string;
  /** Cache ce bouton sur certaines lignes. */
  removeShow?: (row: Row) => boolean;
  actions?: RowAction[];
  /** Tableaux affichés quand on déplie une ligne. */
  children?: (row: Row) => TableConfig[];
}

/** Transforme une énumération en options de liste déroulante. */
export function enumOptions(values: object): Option[] {
  return Object.values(values).map((value) => ({ value, label: toLabel(value) }));
}

/** Les énumérations Java n'ont pas d'accents. */
const ACCENTS: Record<string, string> = {
  tres: 'très', agee: 'âgée', cotier: 'côtier', residentiel: 'résidentiel', decharge: 'décharge',
  envoye: 'envoyé', echec: 'échec', annule: 'annulé', verifier: 'vérifier', verifie: 'vérifié', masque: 'masqué', a: 'à',
  planifie: 'planifié', planifiee: 'planifiée', confirmee: 'confirmée', annulee: 'annulée', remplacee: 'remplacée',
  termine: 'terminé', interieur: 'intérieur', exterieur: 'extérieur', vetements: 'vêtements', sante: 'santé', desert: 'désert',
  affectee: 'affectée', resolue: 'résolue', terminee: 'terminée', hebergement: 'hébergement',
  evacuation: 'évacuation', succes: 'succès', humidite: 'humidité', temperature: 'température', so2: 'SO2', no2: 'NO2', co: 'CO', co2: 'CO2', modere: 'modéré', moderee: 'modérée', eleve: 'élevé', grele: 'grêle', rejete: 'rejeté', valide: 'validé', proposee: 'proposée', acceptee: 'acceptée', medicament: 'médicament',
};

/** EN_ATTENTE devient « En attente ». */
export function toLabel(value: unknown): string {
  const text = String(value ?? '').toLowerCase().split('_').map((word) => ACCENTS[word] ?? word).join(' ');
  return text.charAt(0).toUpperCase() + text.slice(1);
}

/** Demande d'ouverture d'un formulaire en fenêtre modale. */
export interface FormRequest {
  title: string;
  fields: FieldConfig[];
  value?: Row;
  save: (value: Row) => unknown;
}
