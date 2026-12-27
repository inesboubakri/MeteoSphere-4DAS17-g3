import { TestBed } from '@angular/core/testing';
import { AuthBackground } from './auth-background';

describe('AuthBackground', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AuthBackground] }).compileComponents();
    const fixture = TestBed.createComponent(AuthBackground);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
