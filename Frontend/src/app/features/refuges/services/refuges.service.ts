import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { AuthService } from '../../../core/auth/auth.service';
import { API_URL } from '../../../core/http/api';
import { ApiCollection } from '../../../shared/data/api-collection';
import { HelpRequest, Mission, Shelter, Supply, Volunteer } from '../models/refuge.models';

/** Données du microservice Refuges & Entraide, lues à travers le Gateway. */
@Injectable({ providedIn: 'root' })
export class RefugesService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);

  readonly shelters = this.collection<Shelter>('shelters', 'idShelter');
  readonly supplies = this.collection<Supply>('supplies', 'idSupply');
  // Le backend renvoie toutes les lignes à l'admin, et seulement les siennes à un utilisateur.
  readonly requests = this.collection<HelpRequest>('help-requests', 'idRequest');
  readonly volunteers = this.collection<Volunteer>('volunteers', 'idVolunteer');
  readonly missions = this.collection<Mission>('missions', 'idMission');

  constructor() {
    this.load();
  }

  load(): void {
    [this.shelters, this.supplies].forEach((c) => c.load());
    if (this.auth.isLoggedIn()) {
      [this.requests, this.volunteers, this.missions].forEach((c) => c.load());
    }
  }

  shelterName(id: number | null): string {
    return this.shelters.find(id)?.nom ?? '—';
  }

  requestLabel(id: number): string {
    const request = this.requests.find(id);
    return request ? `Demande n° ${id} (${request.zoneId})` : '—';
  }

  volunteerLabel(id: number): string {
    const volunteer = this.volunteers.find(id);
    return volunteer ? `Volontaire n° ${id} (${volunteer.competences})` : '—';
  }

  // Une action change souvent plusieurs tables (places libres, statuts, missions) : tout est relu.
  private collection<T extends object>(path: string, idKey: keyof T & string): ApiCollection<T> {
    return new ApiCollection<T>(this.http, { url: `${API_URL}/${path}`, idKey, changed: () => this.load() });
  }
}
