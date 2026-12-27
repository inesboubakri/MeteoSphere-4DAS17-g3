import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { FormModal } from './form-modal';

describe('FormModal', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [FormModal], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(FormModal);
    fixture.componentRef.setInput('request', { title: 'T', fields: [], save: () => undefined });
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
