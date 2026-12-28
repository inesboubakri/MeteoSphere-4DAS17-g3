import { TestBed } from '@angular/core/testing';
import { Sky } from './sky';
import { hourText, sunAt } from './sun';

describe('Sky', () => {
  it('se crée et s’affiche', () => {
    const fixture = TestBed.createComponent(Sky);
    fixture.componentRef.setInput('code', 'STORM');
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.rain')).toBeTruthy();
    expect(fixture.nativeElement.querySelector('.flash')).toBeTruthy();
  });

  it('calcule le lever et le coucher du soleil à Tunis', () => {
    // Heure de Tunis (UTC+1), quel que soit le fuseau de la machine de test
    const tunis = (month: number, day: number, hour: number) => {
      const date = new Date(2026, month - 1, day, hour);
      date.getTimezoneOffset = () => -60;
      return sunAt(date, 36.8, 10.18);
    };
    const winter = tunis(12, 28, 12);
    expect(Math.abs(winter.sunrise - 7.5)).toBeLessThan(0.1); // 7 h 30
    expect(Math.abs(winter.sunset - 17.18)).toBeLessThan(0.1); // 17 h 11
    const summer = tunis(6, 21, 12);
    expect(Math.abs(summer.sunrise - 5)).toBeLessThan(0.1);
    expect(Math.abs(summer.sunset - 19.67)).toBeLessThan(0.1);
    expect(summer.elevation).toBeGreaterThan(74);
    expect(tunis(12, 28, 23).elevation).toBeLessThan(-13);
    expect(hourText(7.52)).toBe('7 h 31');
    expect(hourText(16.999)).toBe('17 h 00');
  });
});
