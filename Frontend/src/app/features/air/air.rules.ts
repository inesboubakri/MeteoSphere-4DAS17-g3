import { fieldError } from '../../shared/models/field-rules';
import { FieldConfig, Row, enumOptions } from '../../shared/models/table-config';
import { MapPoint } from '../../shared/components/map/map';
import { TachePlanifiee, TypeSourcePollution, UniteFrequence } from './models/air.models';

// Mêmes règles que les DTO du backend (NomValide, Phrase) : ici pour prévenir tout de suite, là-bas pour bloquer.
const NOM = /^(?!.*(?![iI])(\p{L})\1{2})(?=.*\p{L}.*\p{L})[\p{L}\d][\p{L}\p{M}\d '’"«».,:°()/&+–—-]*$/u;
const PHRASE = /^(?!.*(?![iI])(\p{L})\1{2})[^<>{}]*\p{L}{2,}[^<>{}]*\s[^<>{}]*\p{L}{2,}[^<>{}]*$/su;

export const REGLES_NOM: Partial<FieldConfig> = {
  required: true, minLength: 3, maxLength: 100,
  pattern: { regex: NOM, message: 'Ce texte ne ressemble pas à un vrai nom.' },
};
export const REGLES_PHRASE: Partial<FieldConfig> = {
  required: true, minLength: 10, maxLength: 255,
  pattern: { regex: PHRASE, message: 'Écrivez une vraie phrase.' },
};
export const LATITUDE: FieldConfig = { key: 'latitude', label: 'Latitude', type: 'number', required: true, min: -90, max: 90 };
export const LONGITUDE: FieldConfig = { key: 'longitude', label: 'Longitude', type: 'number', required: true, min: -180, max: 180 };

/** « Gabès - Zone » devient « gabes zone ». */
export function simplifier(texte: string): string {
  return texte.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().replace(/[^\p{L}\d]+/gu, ' ').trim();
}

export function existe(liste: { nom: string }[], nom: string): boolean {
  return liste.some((autre) => simplifier(autre.nom) === simplifier(nom));
}

export function erreurNom(nom: string): string {
  return fieldError({ key: 'nom', label: 'Nom', type: 'text', ...REGLES_NOM }, nom);
}

/** Distance à vol d'oiseau (formule de haversine). */
export function distanceKm(lat1: number, lon1: number, lat2: number, lon2: number): number {
  const rad = Math.PI / 180;
  const a = Math.sin(((lat2 - lat1) * rad) / 2) ** 2
    + Math.cos(lat1 * rad) * Math.cos(lat2 * rad) * Math.sin(((lon2 - lon1) * rad) / 2) ** 2;
  return 12742 * Math.asin(Math.sqrt(a));
}

/** Date locale au format d'un champ datetime-local. */
export function dateLocale(date: Date): string {
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}

export function erreurDateMesure(valeur: string): string | null {
  const ilYAUnAn = new Date();
  ilYAUnAn.setFullYear(ilYAUnAn.getFullYear() - 1);
  if (new Date(valeur) > new Date()) return 'La date de mesure ne peut pas être dans le futur.';
  return new Date(valeur) < ilYAUnAn ? 'La mesure date de plus d’un an.' : null;
}

/** Champs d'une source ; le contexte donne sa zone et les autres sources de cette zone. */
export function champsSource(
  polluants: () => { id: number; symbole: string }[],
  contexte: (form: Row, row?: Row) => { zone?: MapPoint; autres: { nom: string }[] },
): FieldConfig[] {
  const position = (form: Row, row?: Row) => {
    const { zone } = contexte(form, row);
    if (!zone || form['latitude'] == null || form['longitude'] == null) return null;
    const km = distanceKm(zone.latitude, zone.longitude, form['latitude'], form['longitude']);
    return km > 50 ? `La source est à ${Math.round(km)} km de la zone : 50 km au maximum.` : null;
  };
  return [
    {
      key: 'nom', label: 'Nom', type: 'text', ...REGLES_NOM,
      check: (nom, form, row) => (existe(contexte(form, row).autres, nom) ? 'Cette zone a déjà une source qui porte ce nom.' : null),
    },
    { key: 'type', label: 'Type', type: 'select', required: true, options: enumOptions(TypeSourcePollution) },
    { key: 'typeEmission', label: 'Type d’émission', type: 'text', ...REGLES_NOM, minLength: 2, hint: 'Exemple : fumées industrielles, trafic routier.' },
    { ...LATITUDE, check: (_, form, row) => position(form, row) },
    { ...LONGITUDE, check: (_, form, row) => position(form, row) },
    {
      key: 'pollutantIds', label: 'Polluants émis', type: 'checklist',
      get options() {
        return polluants().map((p) => ({ value: p.id, label: p.symbole }));
      },
    },
  ];
}

const MINUTES_PAR_UNITE: Record<UniteFrequence, number> = { MINUTES: 1, HEURES: 60, JOURS: 1440 };

/** Champs de la fréquence d'une tâche planifiée. */
export function champsTache(minimumMinutes: number): FieldConfig[] {
  return [
    {
      key: 'intervalle', label: 'Toutes les / tous les', type: 'number', required: true, integer: true, min: 1, max: 1000,
      hint: `Minimum : ${duree(minimumMinutes)}. Maximum : 30 jours.`,
      check: (intervalle, form) => {
        const minutes = intervalle * (MINUTES_PAR_UNITE[form['unite'] as UniteFrequence] ?? NaN);
        if (minutes < minimumMinutes) return `Cette tâche se lance au plus toutes les ${minimumMinutes} minutes.`;
        return minutes > 30 * 1440 ? '30 jours au maximum.' : null;
      },
    },
    { key: 'unite', label: 'Unité', type: 'select', required: true, options: enumOptions(UniteFrequence) },
    {
      key: 'heure', label: 'Heure de lancement', type: 'time', hint: 'Seulement pour une fréquence en jours.',
      requiredIf: (form) => form['unite'] === UniteFrequence.JOURS,
    },
    { key: 'active', label: 'Tâche active', type: 'checkbox' },
  ];
}

function duree(minutes: number): string {
  if (minutes >= 1440) return `${minutes / 1440} jour`;
  return minutes >= 60 ? `${minutes / 60} heure` : `${minutes} minute${minutes > 1 ? 's' : ''}`;
}

/** « Toutes les 10 minutes », « Tous les 2 jours à 07:00 »… */
export function texteFrequence(tache: Pick<TachePlanifiee, 'intervalle' | 'unite' | 'heure'>): string {
  const jours = tache.unite === UniteFrequence.JOURS;
  const unite = tache.unite.toLowerCase();
  const nombre = tache.intervalle > 1 ? `${tache.intervalle} ` : '';
  return `${jours ? 'Tous' : 'Toutes'} les ${nombre}${unite}${jours && tache.heure ? ` à ${tache.heure.slice(0, 5)}` : ''}`;
}
