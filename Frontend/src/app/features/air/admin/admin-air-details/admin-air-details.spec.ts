import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminAirDetails } from './admin-air-details';

describe('AdminAirDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminAirDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminAirDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
