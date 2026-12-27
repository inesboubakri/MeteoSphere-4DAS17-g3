import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminIngestionList } from './admin-ingestion-list';

describe('AdminIngestionList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminIngestionList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminIngestionList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
