import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ReportList } from './report-list';

describe('ReportList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [ReportList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(ReportList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
