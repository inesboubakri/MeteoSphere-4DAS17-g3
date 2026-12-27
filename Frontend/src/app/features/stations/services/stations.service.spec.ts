import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../../../core/auth/auth.service';
import { stationsTables } from '../admin/stations.tables';
import { StationsService } from './stations.service';

function setup(isLoggedIn: boolean, isAdmin: boolean) {
  TestBed.configureTestingModule({
    providers: [
      provideHttpClient(), provideHttpClientTesting(),
      { provide: AuthService, useValue: { isLoggedIn: () => isLoggedIn, isAdmin: () => isAdmin } },
    ],
  });
  return { service: TestBed.inject(StationsService), http: TestBed.inject(HttpTestingController) };
}

describe('StationsService', () => {
  it('un visiteur ne lit que la carte des stations', () => {
    const { http } = setup(false, false);
    http.expectOne('/api/stations');
    http.verify();
  });

  it('un utilisateur lit une station, ses mesures et ses statistiques', () => {
    const { service, http } = setup(true, false);
    http.expectOne('/api/stations');
    http.expectOne('/api/sensors');
    service.loadStation('s1');
    http.expectOne('/api/measurements?idStation=s1').flush([{ idMeasurement: 'm1', idSensor: 'c1' }]);
    http.expectOne('/api/stations/s1/stats').flush([{ idSensor: 'c1', nombre: 1 }]);
    expect(service.measurementsOf('c1')).toHaveLength(1);
    expect(service.stats()).toHaveLength(1);
  });

  it('l’admin envoie une mesure depuis un capteur', () => {
    const { service, http } = setup(true, true);
    const [stations] = stationsTables(service);
    const [sensors] = stations.children!({ idStation: 's3' });
    const [measurements] = sensors.children!({ idSensor: 'c5', type: 'VENT', unite: 'km/h' });
    measurements.create!({ valeur: 85 });
    expect(http.expectOne({ method: 'POST', url: '/api/measurements' }).request.body).toEqual({ valeur: 85, idSensor: 'c5' });
  });
});
