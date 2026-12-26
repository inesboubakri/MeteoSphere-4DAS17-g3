import { champsSource, champsTache, dateLocale, erreurDateMesure, erreurNom, existe, texteFrequence } from './air.rules';
import { fieldError } from '../../shared/models/field-rules';
import { Row } from '../../shared/models/table-config';
import { raisons, ProfilSante, UniteFrequence } from './models/air.models';

describe('règles Air et Santé', () => {
  it('refuse un nom tapé au hasard et accepte un vrai nom', () => {
    for (const nom of ['ssss', '123', 'ab', '@@@@', 'Zone <b>', '  ']) expect(erreurNom(nom), nom).not.toBe('');
    for (const nom of ['Gabès zone industrielle', 'Phase III', 'L’Ariana', 'تونس', 'Route RN1']) expect(erreurNom(nom), nom).toBe('');
  });

  it('trouve un doublon sans tenir compte des accents ni des majuscules', () => {
    expect(existe([{ nom: 'Gabès' }], ' GABES ')).toBe(true);
    expect(existe([{ nom: 'Gabès' }], 'Sfax')).toBe(false);
  });

  it('contrôle la date d’une mesure', () => {
    const jours = (n: number) => dateLocale(new Date(Date.now() + n * 86_400_000));
    expect(erreurDateMesure(jours(1))).toContain('futur');
    expect(erreurDateMesure(jours(-400))).toContain('un an');
    expect(erreurDateMesure(jours(-1))).toBeNull();
  });

  it('refuse une source trop loin de sa zone', () => {
    const latitude = champsSource(() => [], () => ({ zone: { latitude: 36.8, longitude: 10.1 }, autres: [] })).find((f) => f.key === 'latitude')!;
    expect(fieldError(latitude, 33.9, { latitude: 33.9, longitude: 10.1 })).toContain('50 km');
    expect(fieldError(latitude, 36.9, { latitude: 36.9, longitude: 10.1 })).toBe('');
  });

  it('dit à qui s’adresse un conseil', () => {
    const vide = { profil: null, situation: null, ageMin: null, ageMax: null };
    expect(raisons(vide)).toEqual([]);
    expect(raisons({ ...vide, profil: ProfilSante.ASTHMATIQUE, ageMin: 65, ageMax: 120 }, 'O3')).toEqual(['Asthmatique', '65 ans et plus', 'O3']);
  });

  it('fréquence d’une tâche : bornes, heure des jours et texte', () => {
    const erreur = (key: string, form: Row) => fieldError(champsTache(10).find((f) => f.key === key)!, form[key], form);
    expect(erreur('intervalle', { intervalle: 5, unite: 'MINUTES' })).toContain('10 minutes');
    expect(erreur('intervalle', { intervalle: 10, unite: 'HEURES' })).toBe('');
    expect(erreur('intervalle', { intervalle: 31, unite: 'JOURS' })).toContain('30 jours');
    expect(erreur('heure', { heure: null, unite: 'JOURS' })).toBe('Ce champ est obligatoire.');
    expect(erreur('heure', { heure: null, unite: 'HEURES' })).toBe('');
    expect(texteFrequence({ intervalle: 10, unite: UniteFrequence.MINUTES, heure: null })).toBe('Toutes les 10 minutes');
    expect(texteFrequence({ intervalle: 1, unite: UniteFrequence.JOURS, heure: '07:00:00' })).toBe('Tous les jours à 07:00');
  });
});
