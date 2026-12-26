import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../../../core/auth/auth.service';
import { TripAlertsService } from './trip-alerts.service';

describe('TripAlertsService', () => {
  it('lit les alertes seulement après la connexion, puis les marque comme lues', () => {
    const isLoggedIn = signal(false);
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), { provide: AuthService, useValue: { isLoggedIn } }],
    });
    const service = TestBed.inject(TripAlertsService);
    const http = TestBed.inject(HttpTestingController);
    TestBed.tick();
    http.expectNone('/api/trips/alerts');

    isLoggedIn.set(true);
    TestBed.tick();
    http.expectOne('/api/trips/alerts').flush([{ id: 'a1', message: 'Vent fort', lue: false }]);
    expect(service.alerts()[0].message).toBe('Vent fort');

    service.markRead();
    http.expectOne({ method: 'PUT', url: '/api/trips/alerts/lues' }).flush(null);
    http.expectOne('/api/trips/alerts').flush([]);
    TestBed.resetTestingModule();
  });
});
