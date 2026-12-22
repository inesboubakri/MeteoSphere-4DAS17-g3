import { Injectable } from '@angular/core';
import { Collection } from '../../../shared/data/collection';
import {
  CategorieStock, HelpRequest, Mission, Shelter, StatutAide, StatutMission, Supply, TypeAide, Urgence, Volunteer,
} from '../models/refuge.models';

/**
 * Données fictives en mémoire.
 * Futur gateway : http://localhost:8080/api/shelters/** et http://localhost:8080/api/help/**
 */
@Injectable({ providedIn: 'root' })
export class RefugesService {
  readonly shelters = new Collection<Shelter>('idShelter', [
    { idShelter: 1, nom: 'Lycée de Bizerte', latitude: 37.27, longitude: 9.87, zoneId: 'BIZ', capacite: 200, placesLibres: 120, ouvert: true },
    { idShelter: 2, nom: 'Salle couverte de Jendouba', latitude: 36.5, longitude: 8.78, zoneId: 'JEN', capacite: 150, placesLibres: 40, ouvert: true },
    { idShelter: 3, nom: 'Maison des jeunes de Gabès', latitude: 33.88, longitude: 10.1, zoneId: 'GAB', capacite: 80, placesLibres: 80, ouvert: false },
    { idShelter: 4, nom: 'Gymnase de Tunis', latitude: 36.81, longitude: 10.17, zoneId: 'TUN', capacite: 300, placesLibres: 210, ouvert: true },
    { idShelter: 5, nom: 'Centre culturel de Sfax', latitude: 34.74, longitude: 10.76, zoneId: 'SFX', capacite: 120, placesLibres: 64, ouvert: true },
  ]);

  readonly supplies = new Collection<Supply>('idSupply', [
    { idSupply: 1, idShelter: 1, nom: 'Eau minérale', categorie: CategorieStock.EAU, quantite: 600, unite: 'bouteilles' },
    { idSupply: 2, idShelter: 1, nom: 'Couvertures', categorie: CategorieStock.COUVERTURE, quantite: 150, unite: 'pièces' },
    { idSupply: 3, idShelter: 2, nom: 'Trousses de secours', categorie: CategorieStock.MEDICAMENT, quantite: 25, unite: 'trousses' },
    { idSupply: 4, idShelter: 4, nom: 'Repas prêts', categorie: CategorieStock.NOURRITURE, quantite: 420, unite: 'rations' },
    { idSupply: 5, idShelter: 5, nom: 'Couvertures', categorie: CategorieStock.COUVERTURE, quantite: 90, unite: 'pièces' },
  ]);

  readonly requests = new Collection<HelpRequest>('idRequest', [
    { idRequest: 1, userId: 2, idShelter: null, zoneId: 'JEN', latitude: 36.51, longitude: 8.77, typeAide: TypeAide.EVACUATION, urgence: Urgence.CRITIQUE, statut: StatutAide.EN_ATTENTE, dateCreation: '2026-12-21T18:30' },
    { idRequest: 2, userId: 101, idShelter: 1, zoneId: 'BIZ', latitude: 37.26, longitude: 9.86, typeAide: TypeAide.HEBERGEMENT, urgence: Urgence.MOYENNE, statut: StatutAide.AFFECTEE, dateCreation: '2026-12-20T09:00' },
    { idRequest: 3, userId: 2, idShelter: 1, zoneId: 'BIZ', latitude: 37.28, longitude: 9.86, typeAide: TypeAide.HEBERGEMENT, urgence: Urgence.MOYENNE, statut: StatutAide.AFFECTEE, dateCreation: '2026-12-19T20:15' },
    { idRequest: 4, userId: 2, idShelter: 4, zoneId: 'TUN', latitude: 36.8, longitude: 10.19, typeAide: TypeAide.NOURRITURE, urgence: Urgence.FAIBLE, statut: StatutAide.RESOLUE, dateCreation: '2026-12-10T11:00' },
    { idRequest: 5, userId: 101, idShelter: null, zoneId: 'SFX', latitude: 34.75, longitude: 10.75, typeAide: TypeAide.SOINS, urgence: Urgence.CRITIQUE, statut: StatutAide.EN_ATTENTE, dateCreation: '2026-12-22T09:10' },
  ]);

  readonly volunteers = new Collection<Volunteer>('idVolunteer', [
    { idVolunteer: 1, userId: 2, zoneId: 'BIZ', competences: 'Premiers secours', vehicule: true, disponible: true, valide: true },
    { idVolunteer: 2, userId: 102, zoneId: 'JEN', competences: 'Logistique', vehicule: false, disponible: true, valide: false },
  ]);

  readonly missions = new Collection<Mission>('idMission', [
    { idMission: 1, idRequest: 2, idVolunteer: 1, statut: StatutMission.PROPOSEE, dateAffectation: '2026-12-20T10:00', dateFin: null },
    { idMission: 2, idRequest: 1, idVolunteer: 1, statut: StatutMission.ACCEPTEE, dateAffectation: '2026-12-21T19:00', dateFin: null },
    { idMission: 3, idRequest: 4, idVolunteer: 1, statut: StatutMission.TERMINEE, dateAffectation: '2026-12-10T11:30', dateFin: '2026-12-10T13:00' },
  ]);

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

  /** Créer une mission affecte aussi la demande. */
  addMission(idRequest: number, idVolunteer: number): void {
    this.missions.add({ idRequest, idVolunteer, statut: StatutMission.PROPOSEE, dateAffectation: new Date().toISOString().slice(0, 16), dateFin: null });
    this.requests.update(idRequest, { statut: StatutAide.AFFECTEE });
  }

  removeShelter(idShelter: number): void {
    this.supplies.removeWhere((s) => s.idShelter === idShelter);
    this.requests.all().filter((r) => r.idShelter === idShelter).forEach((r) => this.requests.update(r.idRequest, { idShelter: null }));
    this.shelters.remove(idShelter);
  }

  removeRequest(idRequest: number): void {
    this.missions.removeWhere((m) => m.idRequest === idRequest);
    this.requests.remove(idRequest);
  }

  removeVolunteer(idVolunteer: number): void {
    this.missions.removeWhere((m) => m.idVolunteer === idVolunteer);
    this.volunteers.remove(idVolunteer);
  }
}
