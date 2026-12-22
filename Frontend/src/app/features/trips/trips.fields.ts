import { FieldConfig, enumOptions } from '../../shared/models/table-config';
import { StatutVoyage } from './models/trip.models';

/** Champs d'un voyage, utilisés par les formulaires. */
export const TRIP_FIELDS: FieldConfig[] = [
  { key: 'titre', label: 'Titre', type: 'text', required: true },
  { key: 'dateDebut', label: 'Date de début', type: 'date', required: true },
  { key: 'dateFin', label: 'Date de fin', type: 'date', required: true, notBefore: 'dateDebut' },
  { key: 'nbVoyageurs', label: 'Nombre de voyageurs', type: 'number', required: true, min: 1 },
  { key: 'statut', label: 'Statut', type: 'select', required: true, options: enumOptions(StatutVoyage) },
];
