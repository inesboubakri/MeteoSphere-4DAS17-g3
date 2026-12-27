import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { StatusBadge } from './status-badge';

describe('StatusBadge', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [StatusBadge], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(StatusBadge);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
