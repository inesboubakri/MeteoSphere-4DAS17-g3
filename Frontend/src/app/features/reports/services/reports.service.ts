import { Injectable } from '@angular/core';
import { Collection } from '../../../shared/data/collection';
import {
  Badge, CanalNotification, Comment, Gravite, NiveauVigilance, NotificationSubscription, OfficialBulletin, Report,
  ReportPhoto, StatutSignalement, TypePhenomene, TypeVote, VigilanceZone, Vote,
} from '../models/report.models';

/**
 * Données fictives en mémoire.
 * Futur gateway : http://localhost:8080/api/reports/** et http://localhost:8080/api/vigilance/**
 */
@Injectable({ providedIn: 'root' })
export class ReportsService {
  readonly reports = new Collection<Report>('idReport', [
    { idReport: 1, userId: 2, type: TypePhenomene.VENT_FORT, gravite: Gravite.MODEREE, description: 'Arbre couché près du port.', latitude: 37.27, longitude: 9.87, zoneId: 'BIZ', dateCreation: '2026-12-21T16:00', statut: StatutSignalement.EN_ATTENTE, scoreFiabilite: 60 },
    { idReport: 2, userId: 101, type: TypePhenomene.INONDATION, gravite: Gravite.FORTE, description: 'Route coupée à l’entrée de la ville.', latitude: 36.5, longitude: 8.78, zoneId: 'JEN', dateCreation: '2026-12-22T07:30', statut: StatutSignalement.VALIDE, scoreFiabilite: 88 },
    { idReport: 3, userId: 2, type: TypePhenomene.BROUILLARD_DENSE, gravite: Gravite.FAIBLE, description: 'Visibilité très réduite sur l’autoroute.', latitude: 36.8, longitude: 10.18, zoneId: 'TUN', dateCreation: '2026-12-18T06:45', statut: StatutSignalement.VALIDE, scoreFiabilite: 92 },
    { idReport: 4, userId: 101, type: TypePhenomene.POLLUTION_VISIBLE, gravite: Gravite.MODEREE, description: 'Fumée épaisse près de la zone industrielle.', latitude: 33.91, longitude: 10.1, zoneId: 'GAB', dateCreation: '2026-12-22T10:20', statut: StatutSignalement.EN_ATTENTE, scoreFiabilite: 55 },
    { idReport: 5, userId: 102, type: TypePhenomene.GRELE, gravite: Gravite.FORTE, description: 'Grêlons et cultures abîmées.', latitude: 36.78, longitude: 8.69, zoneId: 'JEN', dateCreation: '2026-12-21T14:05', statut: StatutSignalement.VALIDE, scoreFiabilite: 81 },
  ]);

  readonly photos = new Collection<ReportPhoto>('idPhoto', [
    { idPhoto: 1, idReport: 1, url: 'photo-arbre.jpg', dateUpload: '2026-12-21T16:01' },
    { idPhoto: 2, idReport: 3, url: 'brouillard-autoroute.jpg', dateUpload: '2026-12-18T06:46' },
  ]);

  readonly comments = new Collection<Comment>('idComment', [
    { idComment: 1, idReport: 2, userId: 2, idCommentParent: null, contenu: 'Je confirme, l’eau monte encore.', dateCreation: '2026-12-22T08:00' },
    { idComment: 2, idReport: 1, userId: 101, idCommentParent: null, contenu: 'La route est-elle praticable ?', dateCreation: '2026-12-21T17:00' },
    { idComment: 3, idReport: 3, userId: 101, idCommentParent: null, contenu: 'Pareil près de la sortie nord.', dateCreation: '2026-12-18T07:10' },
    { idComment: 4, idReport: 1, userId: 102, idCommentParent: null, contenu: 'Les services municipaux sont sur place.', dateCreation: '2026-12-21T18:20' },
  ]);

  readonly votes = new Collection<Vote>('idVote', [
    { idVote: 1, idReport: 2, userId: 2, valeur: TypeVote.CONFIRME, dateVote: '2026-12-22T08:00' },
    { idVote: 2, idReport: 1, userId: 101, valeur: TypeVote.CONFIRME, dateVote: '2026-12-21T17:05' },
    { idVote: 3, idReport: 1, userId: 102, valeur: TypeVote.CONFIRME, dateVote: '2026-12-21T18:00' },
    { idVote: 4, idReport: 3, userId: 101, valeur: TypeVote.CONFIRME, dateVote: '2026-12-18T07:00' },
  ]);

  readonly badges = new Collection<Badge>('idBadge', [
    { idBadge: 1, userId: 2, nom: 'Première alerte', description: 'Premier signalement envoyé.', dateObtention: '2026-11-03' },
    { idBadge: 2, userId: 2, nom: 'Témoin fiable', description: 'Un signalement noté à plus de 90.', dateObtention: '2026-12-18' },
    { idBadge: 3, userId: 2, nom: 'Voisin solidaire', description: 'Première mission terminée.', dateObtention: '2026-12-10' },
  ]);

  readonly vigilance = new Collection<VigilanceZone>('idVigilance', [
    { idVigilance: 1, zoneId: 'BIZ', typeRisque: TypePhenomene.VENT_FORT, indice: 45, niveau: NiveauVigilance.JAUNE, dateMiseAJour: '2026-12-22T06:00', cause: 'Rafales prévues à 70 km/h' },
    { idVigilance: 2, zoneId: 'JEN', typeRisque: TypePhenomene.INONDATION, indice: 72, niveau: NiveauVigilance.ORANGE, dateMiseAJour: '2026-12-22T07:45', cause: 'Fortes pluies' },
    { idVigilance: 3, zoneId: 'TUN', typeRisque: TypePhenomene.BROUILLARD_DENSE, indice: 18, niveau: NiveauVigilance.VERT, dateMiseAJour: '2026-12-22T05:00', cause: 'Brume matinale' },
    { idVigilance: 4, zoneId: 'SFX', typeRisque: TypePhenomene.ORAGE_VIOLENT, indice: 86, niveau: NiveauVigilance.ROUGE, dateMiseAJour: '2026-12-22T09:30', cause: 'Orages violents attendus ce soir' },
  ]);

  readonly bulletins = new Collection<OfficialBulletin>('idBulletin', [
    { idBulletin: 1, idVigilance: 2, meteorologueId: 1, titre: 'Vigilance orange inondation', message: 'Évitez les oueds.', niveau: NiveauVigilance.ORANGE, dateDebut: '2026-12-22T06:00', dateFin: '2026-12-23T18:00' },
    { idBulletin: 2, idVigilance: 4, meteorologueId: 1, titre: 'Vigilance rouge orages', message: 'Restez à l’abri et évitez les déplacements.', niveau: NiveauVigilance.ROUGE, dateDebut: '2026-12-22T17:00', dateFin: '2026-12-23T06:00' },
  ]);

  readonly subscriptions = new Collection<NotificationSubscription>('idSubscription', [
    { idSubscription: 1, userId: 2, zoneId: 'BIZ', typeRisque: TypePhenomene.VENT_FORT, canal: CanalNotification.IN_APP },
    { idSubscription: 2, userId: 2, zoneId: 'TUN', typeRisque: TypePhenomene.INONDATION, canal: CanalNotification.EMAIL },
    { idSubscription: 3, userId: 2, zoneId: 'SFX', typeRisque: TypePhenomene.ORAGE_VIOLENT, canal: CanalNotification.IN_APP },
  ]);

  /** Position approximative d'une zone, pour la carte de vigilance. */
  zonePosition(zoneId: string): [number, number] {
    const positions: Record<string, [number, number]> = { TUN: [36.8, 10.18], SFX: [34.74, 10.76], BIZ: [37.27, 9.87], JEN: [36.5, 8.78] };
    return positions[zoneId] ?? [35.2, 9.8];
  }

  votesOf(idReport: number, value: TypeVote): number {
    return this.votes.all().filter((v) => v.idReport === idReport && v.valeur === value).length;
  }

  /** Voter, changer son vote, ou le retirer en recliquant : un seul vote par personne. */
  vote(idReport: number, userId: number, valeur: TypeVote): void {
    const current = this.votes.all().find((v) => v.idReport === idReport && v.userId === userId);
    if (!current) this.votes.add({ idReport, userId, valeur, dateVote: new Date().toISOString().slice(0, 16) });
    else if (current.valeur === valeur) this.votes.remove(current.idVote);
    else this.votes.update(current.idVote, { valeur });
  }

  removeReport(idReport: number): void {
    this.photos.removeWhere((p) => p.idReport === idReport);
    this.comments.removeWhere((c) => c.idReport === idReport);
    this.votes.removeWhere((v) => v.idReport === idReport);
    this.reports.remove(idReport);
  }

  removeVigilance(idVigilance: number): void {
    this.bulletins.removeWhere((b) => b.idVigilance === idVigilance);
    this.vigilance.remove(idVigilance);
  }
}
