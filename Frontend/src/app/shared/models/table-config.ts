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
  type: 'text' | 'textarea' | 'number' | 'date' | 'datetime-local' | 'time' | 'select' | 'checkbox';
  options?: Option[];
  required?: boolean;
  min?: number;
  max?: number;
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
  create?: (value: Row) => void;
  update?: (row: Row, value: Row) => void;
  /** Libellé du bouton « Modifier » (par exemple « Corriger »). */
  updateLabel?: string;
  remove?: (row: Row) => void;
  /** Libellé du bouton « Supprimer » (par exemple « Désaffecter »). */
  removeLabel?: string;
  actions?: RowAction[];
  /** Tableaux affichés quand on déplie une ligne. */
  children?: (row: Row) => TableConfig[];
}

/** Transforme une énumération en options de liste déroulante. */
export function enumOptions(values: object): Option[] {
  return Object.values(values).map((value) => ({ value, label: toLabel(value) }));
}

/** EN_ATTENTE devient « En attente ». */
export function toLabel(value: unknown): string {
  const text = String(value ?? '').replace(/_/g, ' ').toLowerCase();
  return text.charAt(0).toUpperCase() + text.slice(1);
}

/** Demande d'ouverture d'un formulaire en fenêtre modale. */
export interface FormRequest {
  title: string;
  fields: FieldConfig[];
  value?: Row;
  save: (value: Row) => void;
}
