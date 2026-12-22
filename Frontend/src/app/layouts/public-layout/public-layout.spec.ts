import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { PublicLayout } from './public-layout';

describe('PublicLayout', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [PublicLayout], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(PublicLayout);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
