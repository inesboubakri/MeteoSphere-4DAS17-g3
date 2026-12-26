import { FieldConfig, Row } from './table-config';

/** Message d'erreur d'un champ, ou '' s'il est correct. */
export function fieldError(field: FieldConfig, value: unknown, form: Row = {}, row?: Row): string {
  const v = typeof value === 'string' ? value.trim() : value;
  if (v === null || v === undefined || v === '' || (Array.isArray(v) && !v.length)) {
    return field.required || field.requiredIf?.(form) ? 'Ce champ est obligatoire.' : '';
  }
  if (field.min !== undefined && Number(v) < field.min) return `La valeur minimale est ${field.min}.`;
  if (field.max !== undefined && Number(v) > field.max) return `La valeur maximale est ${field.max}.`;
  if (field.integer && !Number.isInteger(Number(v))) return 'Entrez un nombre entier.';
  if (typeof v === 'string') {
    if (field.pattern && !field.pattern.regex.test(v)) return field.pattern.message;
    if (field.minLength && v.length < field.minLength) return `Au moins ${field.minLength} caractères.`;
    if (field.maxLength && v.length > field.maxLength) return `${field.maxLength} caractères au maximum (${v.length} saisis).`;
  }
  const start = field.notBefore && form[field.notBefore];
  if (start && String(v) < String(start)) return 'La date ne peut pas précéder la date de début.';
  return field.check?.(v, form, row) ?? '';
}
