import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminStationList } from './admin-station-list';

describe('AdminStationList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminStationList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminStationList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
