import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { CityForecastList } from './city-forecast-list';

describe('CityForecastList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [CityForecastList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(CityForecastList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
