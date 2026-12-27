import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { UserHome } from './user-home';

describe('UserHome', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [UserHome], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(UserHome);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
