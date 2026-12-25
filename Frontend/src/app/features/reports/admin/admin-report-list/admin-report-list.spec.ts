import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminReportList } from './admin-report-list';

describe('AdminReportList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminReportList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminReportList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
