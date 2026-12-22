import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { InfoCard } from './info-card';

describe('InfoCard', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [InfoCard], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(InfoCard);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
