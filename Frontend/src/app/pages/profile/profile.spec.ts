import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Profile } from './profile';

describe('Profile', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [Profile], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(Profile);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
