import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Unsubscribe } from './unsubscribe';

describe('Unsubscribe', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [Unsubscribe], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(Unsubscribe);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
