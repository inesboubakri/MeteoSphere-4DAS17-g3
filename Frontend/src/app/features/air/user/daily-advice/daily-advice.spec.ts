import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { DailyAdvice } from './daily-advice';

describe('DailyAdvice', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [DailyAdvice], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(DailyAdvice);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
