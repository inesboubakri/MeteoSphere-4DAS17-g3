import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { App } from '../../app';
import { ErrorService } from './error.service';

describe('Message d’erreur', () => {
  it('disparaît quand on change de page', async () => {
    await TestBed.configureTestingModule({ imports: [App], providers: [provideRouter([{ path: 'autre', children: [] }])] }).compileComponents();
    const fixture = TestBed.createComponent(App);
    const errors = TestBed.inject(ErrorService);
    errors.message.set('Service indisponible (erreur 503).');
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('erreur 503');
    await TestBed.inject(Router).navigateByUrl('/autre');
    expect(errors.message()).toBe('');
  });
});
