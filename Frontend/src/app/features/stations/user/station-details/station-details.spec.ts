import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { StationDetails } from './station-details';

describe('StationDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [StationDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(StationDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
