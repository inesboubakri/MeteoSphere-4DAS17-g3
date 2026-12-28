import { TestBed } from '@angular/core/testing';
import { Landscape } from './landscape';

describe('Landscape', () => {
  it('se crée et s’affiche', () => {
    const fixture = TestBed.createComponent(Landscape);
    fixture.componentRef.setInput('type', 'DESERT');
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('svg.DESERT .sun')).toBeTruthy();
  });
});
