import { LabelPipe } from './label.pipe';

describe('LabelPipe', () => {
  it('rend une valeur d’énumération lisible', () => {
    expect(new LabelPipe().transform('EN_ATTENTE')).toBe('En attente');
  });
});
