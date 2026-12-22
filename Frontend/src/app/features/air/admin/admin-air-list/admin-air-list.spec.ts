import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminAirList } from './admin-air-list';

describe('AdminAirList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminAirList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminAirList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
