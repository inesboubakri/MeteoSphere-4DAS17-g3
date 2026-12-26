import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../../../core/auth/auth.service';
import { TripsService } from './trips.service';

const trip = { id: 't1', userId: '2', titre: 'Djerba', scoreMeteo: null };
const stop = { id: 's1', ordre: 1, trip: { id: 't1' }, destination: { id: 'd1' } };

describe('TripsService', () => {
  let service: TripsService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(), provideHttpClientTesting(),
        { provide: AuthService, useValue: { isAdmin: () => false, isLoggedIn: () => true } },
      ],
    });
    service = TestBed.inject(TripsService);
    http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/trips').flush([trip]);
    http.expectOne('/api/trip-stops?tripId=t1').flush([stop]);
    http.expectOne('/api/packing-items?tripId=t1').flush([{ id: 'p1', objet: 'Parapluie', trip: { id: 't1' } }]);
    http.expectOne('/api/trip-activities?stopId=s1')
      .flush([{ id: 'a1', heure: '10:00:00', stop: { id: 's1' }, activity: { id: 'x1' }, alternativePluie: { id: 'x2' } }]);
  });

  it('lit les voyages de l’utilisateur avec leurs étapes, activités et bagages', () => {
    expect(service.trips.find('t1')?.userId).toBe(2);
    expect(service.stopsOf('t1')[0].idDestination).toBe('d1');
    expect(service.activitiesOf('s1')[0]).toMatchObject({ heure: '10:00', idActivity: 'x1', alternativePluieId: 'x2' });
    expect(service.packingOf('t1')[0].objet).toBe('Parapluie');
  });

  it('envoie les objets liés au backend', () => {
    service.stops.add({ idTrip: 't1', idDestination: 'd1', ordre: 2 });
    const body = http.expectOne({ method: 'POST', url: '/api/trip-stops' }).request.body;
    expect(body).toEqual({ ordre: 2, trip: { id: 't1' }, destination: { id: 'd1' } });
  });

  it('supprime d’abord les éléments liés, puis le voyage', () => {
    service.removeTrip('t1');
    for (const path of ['trip-activities/a1', 'trip-stops/s1', 'packing-items/p1', 'trips/t1']) {
      http.expectOne({ method: 'DELETE', url: `/api/${path}` }).flush(null);
    }
    http.expectOne('/api/trips');
  });
});
