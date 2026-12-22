import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AirQuality } from './air-quality';

describe('AirQuality', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AirQuality], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AirQuality);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
