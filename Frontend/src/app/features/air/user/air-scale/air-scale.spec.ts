import { TestBed } from '@angular/core/testing';
import { IndiceQualiteAir } from '../../models/air.models';
import { AirScale } from './air-scale';

describe('AirScale', () => {
  it('fait ressortir le niveau actuel', () => {
    const fixture = TestBed.createComponent(AirScale);
    fixture.componentRef.setInput('level', IndiceQualiteAir.TRES_MAUVAIS);
    fixture.detectChanges();
    const page: HTMLElement = fixture.nativeElement;
    expect(page.textContent).toContain('Très mauvais');
    expect([...page.querySelectorAll('.steps span')].findIndex((e) => e.classList.contains('on'))).toBe(3);
  });
});
