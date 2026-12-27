import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RequestForm } from './request-form';

describe('RequestForm', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [RequestForm], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(RequestForm);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
