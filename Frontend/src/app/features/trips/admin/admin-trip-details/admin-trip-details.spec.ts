import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminTripDetails } from './admin-trip-details';

describe('AdminTripDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminTripDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminTripDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
