import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TripForm } from './trip-form';

describe('TripForm', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [TripForm], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(TripForm);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
