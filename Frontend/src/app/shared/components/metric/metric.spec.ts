import { TestBed } from '@angular/core/testing';
import { Metric } from './metric';

describe('Metric', () => {
  it('montre la valeur avec son unité, ou un tiret', () => {
    const fixture = TestBed.createComponent(Metric);
    fixture.componentRef.setInput('value', 0);
    fixture.componentRef.setInput('unit', 'mm');
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('strong').textContent.trim()).toBe('0mm');
    fixture.componentRef.setInput('value', null);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('strong').textContent.trim()).toBe('—');
  });
});
