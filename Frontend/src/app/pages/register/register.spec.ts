import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Register } from './register';

describe('Register', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [Register], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(Register);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
