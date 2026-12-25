import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminReportForm } from './admin-report-form';

describe('AdminReportForm', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminReportForm], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminReportForm);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
