import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RequestList } from './request-list';

describe('RequestList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [RequestList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(RequestList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
