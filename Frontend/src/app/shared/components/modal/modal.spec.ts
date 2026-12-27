import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Modal } from './modal';

describe('Modal', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [Modal], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(Modal);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
