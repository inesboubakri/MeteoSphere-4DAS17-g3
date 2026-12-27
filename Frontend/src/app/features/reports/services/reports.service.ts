import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, forkJoin } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { API_URL } from '../../../core/http/api';
import { ApiCollection } from '../../../shared/data/api-collection';
import {
  Badge, Comment, Gravite, NotificationSubscription, OfficialBulletin, Report, ReportPhoto, StatutSignalement, TypeVote,
  VigilanceZone, Vote,
} from '../models/report.models';

const GRAVITES = Object.values(Gravite);

/** Données du microservice Signalements & Vigilance, lues à travers le Gateway. */
@Injectable({ providedIn: 'root' })
export class ReportsService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  /** Signalements dont les photos, commentaires et votes sont affichés. */
  private readonly opened = new Set<number>();
  private readonly changed = () => this.load();

  // Le backend nomme tous ses identifiants « id » ; les écrans utilisent leurs propres noms.
  readonly reports = this.collection<Report>('reports', 'idReport',
    ({ gravite, lat, lon, creeLe, ...r }) => ({ ...r, gravite: GRAVITES[gravite - 1], latitude: lat, longitude: lon, dateCreation: creeLe }),
    (r) => ({
      type: r.type, gravite: GRAVITES.indexOf(r.gravite) + 1, description: r.description,
      lat: r.latitude, lon: r.longitude, zoneId: r.zoneId,
    }));

  readonly photos = this.collection<ReportPhoto>('photos', 'idPhoto', ({ reportId, ...p }) => ({ ...p, idReport: reportId }));

  readonly comments = this.collection<Comment>('comments', 'idComment',
    ({ reportId, texte, creeLe, ...c }) => ({ ...c, idReport: reportId, contenu: texte, dateCreation: creeLe }),
    (c) => ({ texte: c.contenu }));

  readonly votes = this.collection<Vote>('votes', 'idVote', ({ reportId, ...v }) => ({ ...v, idReport: reportId }));

  readonly badges = this.collection<Badge>('badges', 'idBadge', ({ obtenuLe, ...b }) => ({ ...b, dateObtention: obtenuLe }));

  readonly vigilance = this.collection<VigilanceZone>('vigilance/zones', 'idVigilance',
    ({ zone, misAJour, ...v }) => ({ ...v, zoneId: zone, dateMiseAJour: misAJour }),
    // Le niveau n'est pas envoyé : le backend le calcule à partir de l'indice
    (v) => ({ zone: v.zoneId, typeRisque: v.typeRisque, indice: v.indice, cause: v.cause }));

  readonly bulletins = this.collection<OfficialBulletin>('bulletins', 'idBulletin',
    ({ zone, texte, valideDe, valideJusqua, ...b }) => ({
      ...b, zoneId: zone, message: texte, dateDebut: valideDe?.slice(0, 16), dateFin: valideJusqua?.slice(0, 16),
    }),
    (b) => ({
      zone: b.zoneId, typeRisque: b.typeRisque, niveau: b.niveau, texte: b.message, valideDe: b.dateDebut, valideJusqua: b.dateFin,
    }));

  readonly subscriptions = this.collection<NotificationSubscription>('subscriptions', 'idSubscription',
    ({ zone, ...s }) => ({ ...s, zoneId: zone }),
    (s) => ({ zone: s.zoneId, typeRisque: s.typeRisque }));

  constructor() {
    this.load();
  }

  load(): void {
    this.reports.load();
    this.loadVigilance();
    if (this.auth.isLoggedIn()) {
      this.badges.load();
      // Le backend renvoie tous les abonnements à l'admin, et seulement les siens à un utilisateur.
      this.subscriptions.load();
    }
    this.opened.forEach((id) => this.loadDetails(id));
  }

  /** La carte est relue régulièrement : un autre microservice peut changer le niveau d'une zone. */
  loadVigilance(): void {
    this.vigilance.load();
    this.bulletins.load();
  }

  /** Lit les photos, commentaires et votes d'un signalement, la première fois qu'il est ouvert. */
  open(idReport: number): void {
    if (this.opened.has(idReport)) return;
    this.opened.add(idReport);
    this.loadDetails(idReport);
  }

  private loadDetails(idReport: number): void {
    const read = <T extends { idReport: number }>(path: string, collection: ApiCollection<T>) =>
      collection.list({}, `${API_URL}/reports/${idReport}/${path}`);
    forkJoin([read('photos', this.photos), read('comments', this.comments), read('votes', this.votes)]).subscribe({
      next: ([photos, comments, votes]) => {
        this.photos.set([...this.photos.all().filter((p) => p.idReport !== idReport), ...photos]);
        this.comments.set([...this.comments.all().filter((c) => c.idReport !== idReport), ...comments]);
        this.votes.set([...this.votes.all().filter((v) => v.idReport !== idReport), ...votes]);
      },
      error: () => this.opened.delete(idReport), // signalement supprimé
    });
  }

  votesOf(idReport: number, value: TypeVote): number {
    return this.votes.all().filter((v) => v.idReport === idReport && v.valeur === value).length;
  }

  /** Voter, changer son vote, ou le retirer en recliquant : un seul vote par personne. */
  vote(idReport: number, valeur: TypeVote): void {
    const current = this.votes.all().find((v) => v.idReport === idReport && v.userId === this.auth.userId());
    if (current?.valeur === valeur) this.votes.remove(current.idVote);
    else this.send(this.http.post(`${API_URL}/reports/${idReport}/votes`, { valeur }));
  }

  addPhoto(idReport: number, url: string): void {
    this.send(this.http.post(`${API_URL}/reports/${idReport}/photos`, { url }));
  }

  addComment(idReport: number, texte: string): void {
    this.send(this.http.post(`${API_URL}/reports/${idReport}/comments`, { texte }));
  }

  /** Valider ou rejeter (admin). Une validation change la vigilance de la zone. */
  setStatus(idReport: number, statut: StatutSignalement): void {
    this.send(this.http.patch(`${API_URL}/reports/${idReport}/status`, { statut }));
  }

  /** Compare le signalement aux prévisions (appel synchrone Signalements → Prévisions côté backend). */
  verify(idReport: number): Observable<{ resultat: string }> {
    return this.http.get<{ resultat: string }>(`${API_URL}/reports/${idReport}/verification`);
  }

  private send(request: Observable<unknown>): void {
    request.subscribe({ next: this.changed, error: () => undefined });
  }

  // ponytail: 100 lignes au plus par liste (maximum du backend) ; ajouter une pagination si le projet grandit
  private collection<T extends object>(
    path: string,
    idKey: keyof T & string,
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    fromApi: (json: any) => object,
    toApi?: (item: T) => object,
  ): ApiCollection<T> {
    return new ApiCollection<T>(this.http, {
      url: `${API_URL}/${path}`, idKey, changed: this.changed, params: { size: '100' }, toApi,
      fromApi: ({ id, ...rest }) => ({ ...fromApi(rest), [idKey]: id }) as T,
    });
  }
}
