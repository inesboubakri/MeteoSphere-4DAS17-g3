import { ZONE_FIELD } from '../../shared/data/zones';
import { FieldConfig, enumOptions } from '../../shared/models/table-config';
import { Gravite, TypePhenomene } from './models/report.models';

export const RISK_FIELD: FieldConfig = { key: 'typeRisque', label: 'Risque', type: 'select', required: true, options: enumOptions(TypePhenomene) };

export const REPORT_FIELDS: FieldConfig[] = [
  { key: 'type', label: 'Phénomène', type: 'select', required: true, options: enumOptions(TypePhenomene) },
  { key: 'gravite', label: 'Gravité', type: 'select', required: true, options: enumOptions(Gravite) },
  { key: 'description', label: 'Description', type: 'textarea', required: true, maxLength: 2000 },
  ZONE_FIELD,
  { key: 'latitude', label: 'Latitude', type: 'number', min: -90, max: 90, hint: 'Facultatif : la position sert à repérer les doublons.' },
  { key: 'longitude', label: 'Longitude', type: 'number', min: -180, max: 180 },
];

export const SUBSCRIPTION_FIELDS: FieldConfig[] = [
  ZONE_FIELD,
  { ...RISK_FIELD, required: false, emptyLabel: 'Tous les risques' },
];
