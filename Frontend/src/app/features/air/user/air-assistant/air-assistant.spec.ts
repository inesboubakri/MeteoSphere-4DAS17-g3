import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AirAssistant } from './air-assistant';

describe('AirAssistant', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [AirAssistant], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(AirAssistant);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
