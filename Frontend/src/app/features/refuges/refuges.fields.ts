import { FieldConfig, enumOptions } from '../../shared/models/table-config';
import { TypeAide, Urgence } from './models/refuge.models';

/** Codes de zone communs à tous les microservices (zones.py côté Refuges). */
const ZONES: Record<string, string> = {
  ARI: 'Ariana', BEJ: 'Béja', BEN: 'Ben Arous', BIZ: 'Bizerte', DJE: 'Djerba', GAB: 'Gabès', GAF: 'Gafsa', JEN: 'Jendouba',
  KAI: 'Kairouan', KAS: 'Kasserine', KEB: 'Kébili', MAN: 'La Manouba', KEF: 'Le Kef', MAH: 'Mahdia', MED: 'Médenine',
  MON: 'Monastir', NAB: 'Nabeul', SFX: 'Sfax', SID: 'Sidi Bouzid', SIL: 'Siliana', SOU: 'Sousse', TAT: 'Tataouine',
  TOZ: 'Tozeur', TUN: 'Tunis', ZAG: 'Zaghouan',
};

export const ZONE_FIELD: FieldConfig = {
  key: 'zoneId', label: 'Zone', type: 'select', required: true,
  options: Object.entries(ZONES).map(([value, label]) => ({ value, label })),
};

export const REQUEST_FIELDS: FieldConfig[] = [
  { key: 'typeAide', label: 'Type d’aide', type: 'select', required: true, options: enumOptions(TypeAide) },
  { key: 'urgence', label: 'Urgence', type: 'select', required: true, options: enumOptions(Urgence) },
  ZONE_FIELD,
  { key: 'latitude', label: 'Latitude', type: 'number', required: true, min: -90, max: 90 },
  { key: 'longitude', label: 'Longitude', type: 'number', required: true, min: -180, max: 180 },
];
