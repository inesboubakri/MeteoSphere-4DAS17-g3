import { currentFirst } from './forecasts.tables';

describe('currentFirst', () => {
  it('met l’heure en cours et la suite avant les anciennes prévisions', () => {
    const list = ['2026-12-24T11:00', '2026-12-29T02:00', '2026-12-28T20:00', '2026-12-28T22:00'].map((dateCible) => ({ dateCible }));
    const sorted = currentFirst(list, Date.parse('2026-12-28T22:15')).map((f) => f.dateCible);
    expect(sorted).toEqual(['2026-12-28T22:00', '2026-12-29T02:00', '2026-12-28T20:00', '2026-12-24T11:00']);
  });
});
