import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RequestDetails } from './request-details';

describe('RequestDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [RequestDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(RequestDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
