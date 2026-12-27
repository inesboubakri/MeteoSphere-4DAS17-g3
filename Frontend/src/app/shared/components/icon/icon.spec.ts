import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Icon } from './icon';

describe('Icon', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [Icon], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(Icon);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
