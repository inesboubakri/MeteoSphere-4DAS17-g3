import { HttpClient } from '@angular/common/http';
import { Injectable, effect, inject, signal, untracked } from '@angular/core';
import { Observable, ReplaySubject, tap } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { API_URL } from '../../../core/http/api';
import { HttpCollection } from '../../../shared/data/http-collection';
import { distanceKm } from '../air.rules';
import {
  Abonnement, AirReading, AirZone, AlerteEnvoyee, ConseilDuJour, ConseilOfficiel, HealthAdvice, IndiceQualiteAir, Lieu, NotificationAir, PointAir, Pollutant, PollutionSource,
  SensitivityCache, SourceAffichee, SourceProche, StatistiqueProfil, SyntheseZone, TachePlanifiee, VerificationZone, ZoneQualite, ZoneVent,
} from '../models/air.models';

/** Données du microservice Air & Santé, lues à travers le Gateway. */
@Injectable({ providedIn: 'root' })
export class AirService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  readonly reload = () => this.load();

  readonly zones = new HttpCollection<AirZone>(this.http, `${API_URL}/air-zones`, this.reload);
  readonly sources = new HttpCollection<PollutionSource>(this.http, `${API_URL}/pollution-sources`, this.reload);
  readonly pollutants = new HttpCollection<Pollutant>(this.http, `${API_URL}/pollutants`, this.reload);
  /** Sert à ajouter, corriger et supprimer ; pour lire, voir releves(). */
  readonly readings = new HttpCollection<AirReading>(this.http, `${API_URL}/air-readings`, this.reload);
  readonly advices = new HttpCollection<HealthAdvice>(this.http, `${API_URL}/health-advices`, this.reload);
  /** Conseils du CDC et de MyHealthfinder : tous pour l'administrateur, seulement les siens pour un utilisateur. */
  readonly officiels = new HttpCollection<ConseilOfficiel>(this.http, `${API_URL}/health-advices/externes`, this.reload);
  /** Tous les profils pour l'administrateur ; seulement le sien pour un utilisateur. */
  readonly profiles = new HttpCollection<SensitivityCache>(this.http, `${API_URL}/sensitivity-caches`, this.reload);
  /** Qualité actuelle de chaque zone. */
  readonly qualites = signal<ZoneQualite[]>([]);
  readonly abonnements = signal<Abonnement[]>([]);
  readonly notifications = signal<NotificationAir[]>([]);
  /** Administrateur seulement. */
  readonly alertes = signal<AlerteEnvoyee[]>([]);
  readonly statistics = signal<StatistiqueProfil[]>([]);

  /** Relevés lus zone par zone : les charger tous serait trop lourd avec un import par heure. */
  private readonly relevesParZone = signal<Record<number, AirReading[]>>({});
  private readonly zonesLues = new Set<number>();

  constructor() {
    // Le Gateway demande un token : on charge les données après la connexion.
    effect(() => {
      if (this.auth.isLoggedIn()) untracked(this.reload);
    });
    // La cloche se met à jour sans recharger la page.
    effect((onCleanup) => {
      if (!this.auth.isLoggedIn()) return;
      const timer = setInterval(() => this.chargerNotifications(), 120_000);
      onCleanup(() => clearInterval(timer));
    });
  }

  load(): void {
    this.zones.load();
    this.sources.load();
    this.pollutants.load();
    this.http.get<ZoneQualite[]>(`${API_URL}/air-readings/qualite-zones`)
      .subscribe({ next: (list) => this.qualites.set(list), error: () => this.qualites.set([]) });
    this.zonesLues.forEach((id) => this.chargerReleves(id));
    this.advices.load();
    this.chargerNotifications();
    this.http.get<Abonnement[]>(`${API_URL}/air-alerts/abonnements`)
      .subscribe({ next: (list) => this.abonnements.set(list), error: () => this.abonnements.set([]) });
    if (this.auth.isAdmin()) {
      this.http.get<AlerteEnvoyee[]>(`${API_URL}/air-alerts/historique`)
        .subscribe({ next: (list) => this.alertes.set(list), error: () => this.alertes.set([]) });
      this.profiles.load();
      this.officiels.load();
      this.http.get<StatistiqueProfil[]>(`${API_URL}/sensitivity-caches/statistiques`)
        .subscribe({ next: (list) => this.statistics.set(list), error: () => this.statistics.set([]) });
    } else {
      this.http.get<ConseilOfficiel[]>(`${API_URL}/health-advices/externes/pour-moi`)
        .subscribe({ next: (list) => this.officiels.set(list), error: () => this.officiels.set([]) });
      this.http.get<SensitivityCache>(`${API_URL}/sensitivity-caches/user/${this.auth.userId()}`)
        .subscribe({ next: (profile) => this.profiles.set([profile]), error: () => this.profiles.set([]) });
    }
  }

  /** Relevés d'une zone, du plus récent au plus ancien ; chargés à la première lecture. */
  releves(zoneId: number): AirReading[] {
    if (!this.zonesLues.has(zoneId)) {
      this.zonesLues.add(zoneId);
      queueMicrotask(() => this.chargerReleves(zoneId));
    }
    return this.relevesParZone()[zoneId] ?? [];
  }

  private chargerReleves(zoneId: number): void {
    this.http.get<AirReading[]>(`${API_URL}/air-readings/zone/${zoneId}`).subscribe({
      next: (list) => this.relevesParZone.update((all) => ({ ...all, [zoneId]: list })),
      error: () => undefined,
    });
  }

  /** Appel synchrone Air & Santé -> Prévisions (OpenFeign). */
  vent(zoneId: string): Observable<ZoneVent> {
    return this.http.get<ZoneVent>(`${API_URL}/air-zones/${zoneId}/vent`);
  }

  /** API externe Open-Meteo : crée les relevés actuels de la zone. */
  importerOpenMeteo(zoneId: number): void {
    this.http.post(`${API_URL}/air-readings/import/${zoneId}`, null).subscribe({ next: this.reload, error: () => undefined });
  }

  // ===================== Carte et zones personnelles =====================

  /** Qualité de l'air à un endroit quelconque ; rien n'est enregistré. */
  point(latitude: number, longitude: number): Observable<PointAir> {
    return this.http.get<PointAir>(`${API_URL}/air-zones/point`, { params: { latitude, longitude } });
  }

  sourcesProches(latitude: number, longitude: number, avecMasquees = false): Observable<SourceProche[]> {
    const url = `${API_URL}/pollution-sources/proches${avecMasquees ? '/toutes' : ''}`;
    return this.http.get<SourceProche[]>(url, { params: { latitude, longitude } });
  }

  /** Une seule liste autour d'un point : les sources confirmées d'abord, puis celles trouvées sur la carte. */
  sourcesAutour(latitude: number, longitude: number, trouvees: SourceProche[], zoneId?: number): SourceAffichee[] {
    const confirmees = this.sources.all()
      .map((source) => ({ source, km: distanceKm(latitude, longitude, source.latitude, source.longitude) }))
      .filter(({ source, km }) => source.zoneId === zoneId || km <= 10)
      // La même usine peut être liée à plusieurs zones.
      .filter(({ source }, index, list) => list.findIndex((other) => other.source.nom === source.nom) === index)
      .sort((a, b) => a.km - b.km)
      .map(({ source, km }) => ({ ...source, cle: `c${source.id}`, confirmee: true, lieu: `${km.toFixed(1)} km`.replace('.', ',') }));
    return [
      ...confirmees,
      ...trouvees.filter((t) => !confirmees.some((c) => c.nom === t.nom)).map((t) => ({
        ...t, cle: t.osmId, confirmee: false, lieu: `${t.distanceKm} km`.replace('.', ','),
      })),
    ];
  }

  masquerSource(osmId: string, masquee: boolean): Observable<unknown> {
    const url = `${API_URL}/pollution-sources/masquees`;
    return masquee ? this.http.put(url, null, { params: { osmId } }) : this.http.delete(url, { params: { osmId } });
  }

  ajouterAMesZones(nom: string, latitude: number, longitude: number): Observable<AirZone> {
    return this.http.post<AirZone>(`${API_URL}/air-zones/mes-zones`, { nom, latitude, longitude }).pipe(tap(this.reload));
  }

  retirerDeMesZones(id: number): void {
    this.http.delete(`${API_URL}/air-zones/mes-zones/${id}`).subscribe({ next: this.reload, error: () => undefined });
  }

  /** Vrais lieux qui portent ce nom. */
  chercherLieux(nom: string): Observable<Lieu[]> {
    return this.http.get<Lieu[]>(`${API_URL}/air-zones/lieux`, { params: { nom } });
  }

  /** Doublon, vrai lieu, point en mer : contrôlé par le backend sans rien enregistrer. */
  verifierZone(id: number | undefined, nom: string, latitude: number, longitude: number): Observable<VerificationZone> {
    return this.http.get<VerificationZone>(`${API_URL}/air-zones/verification`, { params: { nom, latitude, longitude, ...(id ? { id } : {}) } });
  }

  /** Sans rechargement : le formulaire de zone recharge une seule fois, à la fin. */
  enregistrerZone(id: number | undefined, zone: object): Observable<AirZone> {
    return id ? this.http.put<AirZone>(`${API_URL}/air-zones/${id}`, zone) : this.http.post<AirZone>(`${API_URL}/air-zones`, zone);
  }

  enregistrerSource(id: number | undefined, source: object): Observable<PollutionSource> {
    const url = `${API_URL}/pollution-sources`;
    return id ? this.http.put<PollutionSource>(`${url}/${id}`, source) : this.http.post<PollutionSource>(url, source);
  }

  supprimerSource(id: number): Observable<unknown> {
    return this.http.delete(`${API_URL}/pollution-sources/${id}`);
  }

  // ===================== Alertes, conseils du jour, assistant =====================

  abonnement(zoneId: number): Abonnement | undefined {
    return this.abonnements().find((a) => a.zoneId === zoneId);
  }

  alerter(zoneId: number, actif: boolean): void {
    const url = `${API_URL}/air-alerts/abonnements/${zoneId}`;
    (actif ? this.http.put(url, null) : this.http.delete(url)).subscribe({ next: this.reload, error: () => undefined });
  }

  seDesabonner(jeton: string): Observable<unknown> {
    return this.http.post(`${API_URL}/air-alerts/desabonnement`, null, { params: { jeton } });
  }

  chargerNotifications(): void {
    this.http.get<NotificationAir[]>(`${API_URL}/air-alerts/notifications`)
      .subscribe({ next: (list) => this.notifications.set(list), error: () => undefined });
  }

  marquerNotificationsLues(): void {
    this.http.put(`${API_URL}/air-alerts/notifications/lues`, null)
      .subscribe({ next: () => this.chargerNotifications(), error: () => undefined });
  }

  renvoyerAlerte(id: number): void {
    this.http.post(`${API_URL}/air-alerts/${id}/renvoyer`, null).subscribe({ next: this.reload, error: () => undefined });
  }

  conseilDuJour(zoneId: number): Observable<ConseilDuJour> {
    return this.http.get<ConseilDuJour>(`${API_URL}/health-advices/du-jour`, { params: { zoneId } });
  }

  demander(question: string, zoneId: number, historique: { parAssistant: boolean; texte: string }[]): Observable<{ texte: string; parIa: boolean }> {
    return this.http.post<{ texte: string; parIa: boolean }>(`${API_URL}/air-assistant`, { question, zoneId, historique });
  }

  // ===================== Recherches et rapports =====================

  synthese(jours: number): Observable<SyntheseZone[]> {
    return this.http.get<SyntheseZone[]>(`${API_URL}/air-readings/synthese`, { params: { jours } });
  }

  relevesParPeriode(zoneId: number, pollutantId: number, dateDebut: string, dateFin: string): Observable<AirReading[]> {
    return this.http.get<AirReading[]>(`${API_URL}/air-readings/recherche`, { params: { zoneId, pollutantId, dateDebut, dateFin } });
  }

  /** Dernier relevé de chaque polluant dans une zone. */
  derniersReleves(zoneId: string): Observable<AirReading[]> {
    return this.http.get<AirReading[]>(`${API_URL}/air-readings/zone/${zoneId}/derniers`);
  }

  // ===================== Affecter / désaffecter =====================

  affecterZone(sourceId: number, zoneId: number): Observable<unknown> {
    return this.put(`pollution-sources/${sourceId}/affecter-zone/${zoneId}`);
  }

  desaffecterZone(sourceId: number): void {
    this.put(`pollution-sources/${sourceId}/desaffecter-zone`);
  }

  /** Même adresse pour les sources (pollution-sources) et les profils (sensitivity-caches). */
  affecterPolluant(ressource: 'pollution-sources' | 'sensitivity-caches', id: number, pollutantId: number): Observable<unknown> {
    return this.put(`${ressource}/${id}/affecter-polluant/${pollutantId}`);
  }

  desaffecterPolluant(ressource: 'pollution-sources' | 'sensitivity-caches', id: number, pollutantId: number): void {
    this.put(`${ressource}/${id}/desaffecter-polluant/${pollutantId}`);
  }

  private put(path: string): Observable<unknown> {
    const resultat = new ReplaySubject<unknown>(1);
    this.http.put(`${API_URL}/${path}`, null).pipe(tap(this.reload)).subscribe(resultat);
    return resultat;
  }

  // ===================== Tâches planifiées =====================

  taches(): Observable<TachePlanifiee[]> {
    return this.http.get<TachePlanifiee[]>(`${API_URL}/scheduled-tasks`);
  }

  modifierTache(nom: string, frequence: object): Observable<TachePlanifiee> {
    return this.http.put<TachePlanifiee>(`${API_URL}/scheduled-tasks/${nom}`, frequence);
  }

  lancerTache(nom: string): Observable<TachePlanifiee> {
    return this.http.post<TachePlanifiee>(`${API_URL}/scheduled-tasks/${nom}/execution`, null);
  }

  zoneName(id: number | null): string {
    return this.zones.find(id)?.nom ?? '—';
  }

  pollutantName(id: number | null): string {
    return this.pollutants.find(id)?.symbole ?? '—';
  }

  /** Zones qui ne sont pas « Bon », les plus polluées d'abord. */
  plusPolluees(nombre: number): ZoneQualite[] {
    const niveaux = Object.values(IndiceQualiteAir);
    return this.qualites()
      .filter((q) => !q.ancienne && q.indice !== IndiceQualiteAir.BON)
      .sort((a, b) => niveaux.indexOf(b.indice) - niveaux.indexOf(a.indice))
      .slice(0, nombre);
  }

  qualite(zoneId: number | undefined): ZoneQualite | undefined {
    return this.qualites().find((q) => q.zoneId === zoneId);
  }
}
