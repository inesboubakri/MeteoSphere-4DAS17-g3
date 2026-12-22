import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ObservationList } from './observation-list';

describe('ObservationList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [ObservationList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(ObservationList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
