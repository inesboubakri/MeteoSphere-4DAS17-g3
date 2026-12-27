import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ShelterMap } from './shelter-map';

describe('ShelterMap', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [ShelterMap], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(ShelterMap);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
