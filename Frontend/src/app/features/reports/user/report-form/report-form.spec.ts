import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ReportForm } from './report-form';

describe('ReportForm', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [ReportForm], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(ReportForm);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
