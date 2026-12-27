import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ZoneDetails } from './zone-details';

describe('ZoneDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [ZoneDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(ZoneDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
