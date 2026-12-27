import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { HealthProfileForm } from './health-profile-form';

describe('HealthProfileForm', () => {
  it('se crée et s’affiche', async () => {
    await TestBed.configureTestingModule({ imports: [HealthProfileForm], providers: [provideRouter([])] }).compileComponents();
    const fixture = TestBed.createComponent(HealthProfileForm);
    fixture.detectChanges();
    expect(fixture.componentInstance).toBeTruthy();
  });
});
