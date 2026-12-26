import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AlertToggle } from './alert-toggle';

describe('AlertToggle', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AlertToggle], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AlertToggle);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
