import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminReportDetails } from './admin-report-details';

describe('AdminReportDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminReportDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminReportDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
