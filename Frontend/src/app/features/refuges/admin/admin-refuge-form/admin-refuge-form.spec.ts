import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminRefugeForm } from './admin-refuge-form';

describe('AdminRefugeForm', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminRefugeForm], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminRefugeForm);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
