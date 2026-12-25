import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ReportDetails } from './report-details';

describe('ReportDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [ReportDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(ReportDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
