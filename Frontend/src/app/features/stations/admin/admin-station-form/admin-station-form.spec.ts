import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminStationForm } from './admin-station-form';

describe('AdminStationForm', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminStationForm], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminStationForm);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
