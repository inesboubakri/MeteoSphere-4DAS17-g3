import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminAirForm } from './admin-air-form';

describe('AdminAirForm', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminAirForm], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminAirForm);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
