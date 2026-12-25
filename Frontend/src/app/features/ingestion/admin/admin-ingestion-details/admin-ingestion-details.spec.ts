import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminIngestionDetails } from './admin-ingestion-details';

describe('AdminIngestionDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminIngestionDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminIngestionDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
