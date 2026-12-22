import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { StationList } from './station-list';

describe('StationList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [StationList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(StationList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
