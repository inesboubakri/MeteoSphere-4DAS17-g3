import { TestBed } from '@angular/core/testing';
import { WeatherIcon } from './weather-icon';

describe('WeatherIcon', () => {
  it('dessine les codes connus et garde les autres tels quels', () => {
    const fixture = TestBed.createComponent(WeatherIcon);
    const element: HTMLElement = fixture.nativeElement;
    fixture.componentRef.setInput('code', 'RAIN');
    fixture.detectChanges();
    expect(element.querySelector('.drops')).toBeTruthy();
    fixture.componentRef.setInput('code', '🌪️');
    fixture.detectChanges();
    expect(element.textContent?.trim()).toBe('🌪️');
  });
});
