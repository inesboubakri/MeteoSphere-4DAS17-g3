import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ObservationDetails } from './observation-details';

describe('ObservationDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [ObservationDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(ObservationDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
