import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Navbar } from './navbar';

describe('Navbar', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [Navbar], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(Navbar);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
