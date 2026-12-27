import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminTripForm } from './admin-trip-form';

describe('AdminTripForm', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminTripForm], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminTripForm);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
