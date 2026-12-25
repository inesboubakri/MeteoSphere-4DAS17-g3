import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminStationDetails } from './admin-station-details';

describe('AdminStationDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminStationDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminStationDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
