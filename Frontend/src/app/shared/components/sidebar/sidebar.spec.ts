import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Sidebar } from './sidebar';

describe('Sidebar', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [Sidebar], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(Sidebar);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
