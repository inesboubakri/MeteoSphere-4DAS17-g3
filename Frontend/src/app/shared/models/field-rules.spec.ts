import { fieldError } from './field-rules';
import { FieldConfig } from './table-config';

describe('fieldError', () => {
  const champ = (plus: Partial<FieldConfig>): FieldConfig => ({ key: 'x', label: 'X', type: 'text', ...plus });

  it('contrôle obligatoire, bornes, longueur et format', () => {
    expect(fieldError(champ({ required: true }), '   ')).toContain('obligatoire');
    expect(fieldError(champ({}), '')).toBe('');
    expect(fieldError(champ({ min: 0 }), -1)).toContain('minimale');
    expect(fieldError(champ({ max: 120, integer: true }), 30.5)).toContain('entier');
    expect(fieldError(champ({ minLength: 3 }), 'ab')).toContain('Au moins 3');
    expect(fieldError(champ({ maxLength: 3 }), 'abcd')).toContain('maximum');
    expect(fieldError(champ({ pattern: { regex: /^a+$/, message: 'Que des a' } }), 'b')).toBe('Que des a');
  });

  it('compare avec les autres champs', () => {
    expect(fieldError(champ({ notBefore: 'debut' }), '2026-01-01', { debut: '2026-02-01' })).toContain('précéder');
    expect(fieldError(champ({ check: (v, form) => (v === form['autre'] ? 'Doublon' : null) }), 'a', { autre: 'a' })).toBe('Doublon');
  });
});
