import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminRefugeList } from './admin-refuge-list';

describe('AdminRefugeList', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminRefugeList], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminRefugeList);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
