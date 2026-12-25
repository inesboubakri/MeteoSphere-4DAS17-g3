import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminRefugeDetails } from './admin-refuge-details';

describe('AdminRefugeDetails', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminRefugeDetails], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminRefugeDetails);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
