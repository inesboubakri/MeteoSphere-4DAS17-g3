import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { StatCard } from './stat-card';

describe('StatCard', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [StatCard], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(StatCard);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
