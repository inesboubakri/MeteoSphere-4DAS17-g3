import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminForecastList } from './admin-forecast-list';

describe('AdminForecastList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminForecastList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminForecastList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
