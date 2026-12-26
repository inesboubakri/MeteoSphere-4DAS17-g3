import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../../../core/auth/auth.service';
import { StatutMission } from '../models/refuge.models';
import { RefugesService } from './refuges.service';

function setup(loggedIn: boolean) {
  TestBed.configureTestingModule({
    providers: [
      provideHttpClient(), provideHttpClientTesting(),
      { provide: AuthService, useValue: { isLoggedIn: () => loggedIn } },
    ],
  });
  const service = TestBed.inject(RefugesService);
  const http = TestBed.inject(HttpTestingController);
  http.expectOne('/api/shelters').flush([{ idShelter: 4, nom: 'Gymnase de Tunis', ouvert: true }]);
  http.expectOne('/api/supplies').flush([]);
  return { service, http };
}

describe('RefugesService', () => {
  it('un visiteur lit seulement les abris et les stocks', () => {
    const { service, http } = setup(false);
    expect(service.shelterName(4)).toBe('Gymnase de Tunis');
    http.verify();
  });

  it('accepter une mission l’envoie au backend puis relit tout', () => {
    const { service, http } = setup(true);
    http.expectOne('/api/help-requests').flush([]);
    http.expectOne('/api/volunteers').flush([]);
    http.expectOne('/api/missions').flush([{ idMission: 1, statut: StatutMission.PROPOSEE }]);

    service.missions.update(1, { statut: StatutMission.ACCEPTEE });
    const put = http.expectOne({ method: 'PUT', url: '/api/missions/1' });
    expect(put.request.body).toMatchObject({ statut: 'ACCEPTEE' });
    put.flush({});
    http.expectOne('/api/missions');
    http.expectOne('/api/help-requests');
  });
});
