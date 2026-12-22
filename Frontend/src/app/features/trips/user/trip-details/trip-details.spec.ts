import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TripDetails } from './trip-details';

describe('TripDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [TripDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(TripDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
