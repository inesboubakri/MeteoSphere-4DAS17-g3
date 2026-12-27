import { FieldConfig } from '../models/table-config';

/** Codes de zone communs à tous les microservices : nom et position. */
const ZONES: Record<string, [nom: string, latitude: number, longitude: number]> = {
  ARI: ['Ariana', 36.87, 10.16], BEJ: ['Béja', 36.73, 9.18], BEN: ['Ben Arous', 36.75, 10.22], BIZ: ['Bizerte', 37.27, 9.87],
  DJE: ['Djerba', 33.81, 10.85], GAB: ['Gabès', 33.88, 10.1], GAF: ['Gafsa', 34.43, 8.78], JEN: ['Jendouba', 36.5, 8.78],
  KAI: ['Kairouan', 35.68, 10.1], KAS: ['Kasserine', 35.17, 8.84], KEB: ['Kébili', 33.7, 8.97], MAN: ['La Manouba', 36.81, 10.1],
  KEF: ['Le Kef', 36.17, 8.7], MAH: ['Mahdia', 35.5, 11.06], MED: ['Médenine', 33.35, 10.51], MON: ['Monastir', 35.76, 10.81],
  NAB: ['Nabeul', 36.46, 10.74], SFX: ['Sfax', 34.74, 10.76], SID: ['Sidi Bouzid', 35.04, 9.49], SIL: ['Siliana', 36.09, 9.37],
  SOU: ['Sousse', 35.83, 10.64], TAT: ['Tataouine', 32.93, 10.45], TOZ: ['Tozeur', 33.92, 8.13], TUN: ['Tunis', 36.81, 10.18],
  ZAG: ['Zaghouan', 36.4, 10.14],
};

export const ZONE_FIELD: FieldConfig = {
  key: 'zoneId', label: 'Zone', type: 'select', required: true,
  options: Object.entries(ZONES).map(([value, [label]]) => ({ value, label })),
};

export function zoneName(zoneId: string): string {
  return ZONES[zoneId]?.[0] ?? zoneId;
}

/** Position d'une zone, ou rien si le code est inconnu. */
export function zonePosition(zoneId: string): { latitude: number; longitude: number } | undefined {
  const zone = ZONES[zoneId];
  return zone && { latitude: zone[1], longitude: zone[2] };
}
