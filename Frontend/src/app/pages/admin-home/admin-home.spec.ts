import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AdminHome } from './admin-home';

describe('AdminHome', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AdminHome], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AdminHome);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
