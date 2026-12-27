import { TestBed } from '@angular/core/testing';
import { TripsService } from './trips.service';

describe('TripsService', () => {
  it('supprime un voyage avec ses étapes, activités et bagages', () => {
    const service = TestBed.inject(TripsService);
    service.removeTrip(1);
    expect(service.trips.find(1)).toBeUndefined();
    expect(service.stopsOf(1)).toEqual([]);
    expect(service.activitiesOf(1)).toEqual([]);
    expect(service.packingOf(1)).toEqual([]);
  });

  it('ajoute une destination avec un nouvel identifiant', () => {
    const service = TestBed.inject(TripsService);
    const added = service.destinations.add({ nom: 'Tozeur' });
    expect(service.destinations.find(added.idDestination)?.nom).toBe('Tozeur');
  });
});
