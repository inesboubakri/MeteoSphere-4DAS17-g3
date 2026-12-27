import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { UserLayout } from './user-layout';

describe('UserLayout', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [UserLayout], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(UserLayout);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
