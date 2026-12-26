import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { PointPanel } from './point-panel';

describe('PointPanel', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [PointPanel], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(PointPanel);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
