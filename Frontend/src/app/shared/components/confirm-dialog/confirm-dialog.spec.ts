import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ConfirmDialog } from './confirm-dialog';

describe('ConfirmDialog', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [ConfirmDialog], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(ConfirmDialog);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
