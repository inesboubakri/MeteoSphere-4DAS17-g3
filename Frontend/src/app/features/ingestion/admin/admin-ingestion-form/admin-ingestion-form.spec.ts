import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminIngestionForm } from './admin-ingestion-form';

describe('AdminIngestionForm', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminIngestionForm], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminIngestionForm);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
