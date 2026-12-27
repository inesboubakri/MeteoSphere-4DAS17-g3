import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminTripList } from './admin-trip-list';

describe('AdminTripList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminTripList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminTripList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
