import { FieldConfig, enumOptions } from '../../shared/models/table-config';
import { CanalNotification, Gravite, TypePhenomene } from './models/report.models';

export const REPORT_FIELDS: FieldConfig[] = [
  { key: 'type', label: 'Phénomène', type: 'select', required: true, options: enumOptions(TypePhenomene) },
  { key: 'gravite', label: 'Gravité', type: 'select', required: true, options: enumOptions(Gravite) },
  { key: 'description', label: 'Description', type: 'textarea', required: true },
  { key: 'zoneId', label: 'Zone', type: 'text', required: true },
  { key: 'latitude', label: 'Latitude', type: 'number', required: true, min: -90, max: 90 },
  { key: 'longitude', label: 'Longitude', type: 'number', required: true, min: -180, max: 180 },
];

export const SUBSCRIPTION_FIELDS: FieldConfig[] = [
  { key: 'zoneId', label: 'Zone', type: 'text', required: true },
  { key: 'typeRisque', label: 'Risque', type: 'select', required: true, options: enumOptions(TypePhenomene) },
  { key: 'canal', label: 'Canal', type: 'select', required: true, options: enumOptions(CanalNotification) },
];
