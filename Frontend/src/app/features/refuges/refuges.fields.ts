import { FieldConfig, enumOptions } from '../../shared/models/table-config';
import { TypeAide, Urgence } from './models/refuge.models';

export const REQUEST_FIELDS: FieldConfig[] = [
  { key: 'typeAide', label: 'Type d’aide', type: 'select', required: true, options: enumOptions(TypeAide) },
  { key: 'urgence', label: 'Urgence', type: 'select', required: true, options: enumOptions(Urgence) },
  { key: 'zoneId', label: 'Zone', type: 'text', required: true },
  { key: 'latitude', label: 'Latitude', type: 'number', required: true, min: -90, max: 90 },
  { key: 'longitude', label: 'Longitude', type: 'number', required: true, min: -180, max: 180 },
];
