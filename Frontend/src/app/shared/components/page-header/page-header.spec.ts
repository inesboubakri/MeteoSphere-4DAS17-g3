import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { PageHeader } from './page-header';

describe('PageHeader', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [PageHeader], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(PageHeader);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
