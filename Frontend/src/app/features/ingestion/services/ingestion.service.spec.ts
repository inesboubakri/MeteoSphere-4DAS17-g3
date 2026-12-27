import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../../../core/auth/auth.service';
import { IngestionService } from './ingestion.service';

function setup(isAdmin: boolean) {
  TestBed.configureTestingModule({
    providers: [
      provideHttpClient(), provideHttpClientTesting(),
      { provide: AuthService, useValue: { isLoggedIn: () => true, isAdmin: () => isAdmin } },
    ],
  });
  return { service: TestBed.inject(IngestionService), http: TestBed.inject(HttpTestingController) };
}

describe('IngestionService', () => {
  it('un utilisateur lit seulement les zones et les dernières observations', () => {
    const { service, http } = setup(false);
    http.expectOne('/api/monitored-zones').flush([{ idZone: 'TUN', nom: 'Tunis' }]);
    http.expectOne('/api/raw-observations/latest').flush([{ idObservation: 'o1', zoneId: 'TUN' }]);
    expect(service.zoneName('TUN')).toBe('Tunis');
    expect(service.observations.all()).toHaveLength(1);
    http.verify();
  });

  it('l’admin lit tout et corrige seulement le payload', () => {
    const { service, http } = setup(true);
    ['monitored-zones', 'providers', 'ingestion-jobs', 'ingestion-errors'].forEach((path) => http.expectOne(`/api/${path}`));
    http.expectOne('/api/raw-observations').flush([{ idObservation: 'o1', zoneId: 'TUN', payload: '{}' }]);
    service.observations.update('o1', { payload: '{"a":1}' });
    expect(http.expectOne({ method: 'PUT', url: '/api/raw-observations/o1' }).request.body).toEqual({ payload: '{"a":1}' });
    http.verify();
  });
});
