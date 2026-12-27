import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../../../core/auth/auth.service';
import { TypeVote } from '../models/report.models';
import { ReportsService } from './reports.service';

const page = (...content: object[]) => ({ content, page: 0, size: 100, totalElements: content.length, totalPages: 1 });
const REPORT = { id: 7, userId: 3, type: 'INONDATION', gravite: 4, lat: 36.8, lon: 10.2, zoneId: 'TUN', statut: 'EN_ATTENTE', creeLe: '2026-12-27T10:00:00' };

function setup(loggedIn: boolean) {
  TestBed.configureTestingModule({
    providers: [
      provideHttpClient(), provideHttpClientTesting(),
      { provide: AuthService, useValue: { isLoggedIn: () => loggedIn, userId: () => 2 } },
    ],
  });
  const service = TestBed.inject(ReportsService);
  const http = TestBed.inject(HttpTestingController);
  http.expectOne('/api/reports?size=100').flush(page(REPORT));
  http.expectOne('/api/vigilance/zones?size=100').flush(page({ id: 1, zone: 'TUN', niveau: 'ROUGE' }));
  http.expectOne('/api/bulletins?size=100').flush(page());
  return { service, http };
}

describe('ReportsService', () => {
  it('un visiteur lit la carte, avec les noms utilisés par les écrans', () => {
    const { service, http } = setup(false);
    expect(service.reports.find(7)).toMatchObject({ gravite: 'FORTE', latitude: 36.8, dateCreation: '2026-12-27T10:00:00' });
    expect(service.vigilance.all()[0]).toMatchObject({ idVigilance: 1, zoneId: 'TUN' });
    http.verify();
  });

  it('modifier renvoie la gravité en nombre ; voter, puis recliquer retire le vote', () => {
    const { service, http } = setup(true);
    service.reports.update(7, { zoneId: 'SFX' });
    expect(http.expectOne({ method: 'PUT', url: '/api/reports/7' }).request.body).toMatchObject({ gravite: 4, lat: 36.8, zoneId: 'SFX' });

    service.open(7);
    http.expectOne('/api/reports/7/photos?size=100').flush([]);
    http.expectOne('/api/reports/7/comments?size=100').flush([]);
    http.expectOne('/api/reports/7/votes?size=100').flush([{ id: 5, reportId: 7, userId: 2, valeur: 'CONFIRME' }]);
    expect(service.votesOf(7, TypeVote.CONFIRME)).toBe(1);
    service.vote(7, TypeVote.CONTESTE);
    http.expectOne({ method: 'POST', url: '/api/reports/7/votes' });
    service.vote(7, TypeVote.CONFIRME);
    http.expectOne({ method: 'DELETE', url: '/api/votes/5' });
  });
});
