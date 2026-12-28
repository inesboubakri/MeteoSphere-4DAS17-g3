import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { DaySky, valueAt } from './day-sky';

describe('DaySky', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [DaySky], providers: [provideHttpClient(), provideHttpClientTesting()] }).compileComponents();
    const fixture = TestBed.createComponent(DaySky);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('passe par chaque valeur et reste entre deux heures voisines', () => {
    const values = [10, 20, 10, 14];
    values.forEach((value, i) => expect(valueAt(values, i)).toBeCloseTo(value));
    expect(valueAt(values, 0.5)).toBeGreaterThan(10);
    expect(valueAt(values, 0.5)).toBeLessThan(20);
  });
});
