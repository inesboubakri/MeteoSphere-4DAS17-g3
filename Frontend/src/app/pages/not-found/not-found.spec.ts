import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { NotFound } from './not-found';

describe('NotFound', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [NotFound], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(NotFound);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
