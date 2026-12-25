import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TripList } from './trip-list';

describe('TripList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [TripList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(TripList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
