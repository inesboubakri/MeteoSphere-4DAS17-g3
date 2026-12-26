import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { LineChart } from './line-chart';

describe('LineChart', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [LineChart], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(LineChart);
    fixture.componentRef.setInput('points', [{ date: '2026-12-26T08:00:00', value: 12 }, { date: '2026-12-26T09:00:00', value: 60 }]);
    fixture.componentRef.setInput('threshold', 50);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
