import { CellPipe } from './cell.pipe';

describe('CellPipe', () => {
  it('formate les booléens et les dates', () => {
    const pipe = new CellPipe();
    expect(pipe.transform({ ok: true }, { key: 'ok', label: '', type: 'bool' })).toBe('Oui');
    expect(pipe.transform({ d: '2026-12-22' }, { key: 'd', label: '', type: 'date' })).toBe('22/12/2026');
  });
});
