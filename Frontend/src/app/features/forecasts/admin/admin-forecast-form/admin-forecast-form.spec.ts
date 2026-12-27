import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminForecastForm } from './admin-forecast-form';

describe('AdminForecastForm', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminForecastForm], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminForecastForm);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
