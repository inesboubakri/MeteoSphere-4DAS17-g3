import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ForecastDetails } from './forecast-details';

describe('ForecastDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [ForecastDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(ForecastDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
