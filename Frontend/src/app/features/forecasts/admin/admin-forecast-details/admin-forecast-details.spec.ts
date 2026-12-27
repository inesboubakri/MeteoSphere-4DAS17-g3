import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminForecastDetails } from './admin-forecast-details';

describe('AdminForecastDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminForecastDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminForecastDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
