import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { MapView } from './map';

describe('MapView', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [MapView], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(MapView);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
