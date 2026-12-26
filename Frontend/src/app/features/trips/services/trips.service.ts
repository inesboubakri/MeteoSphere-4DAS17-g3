import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, concat, forkJoin, map, of, switchMap, tap } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { API_URL } from '../../../core/http/api';
import { ApiCollection } from '../../../shared/data/api-collection';
import { Shelter } from '../../refuges/models/refuge.models';
import {
  Activity, Destination, DestinationClimate, PackingItem, Trip, TripActivity, TripEvaluation, TripStop,
} from '../models/trip.models';

const link = (id: string | null | undefined) => (id ? { id } : null);

/** Lit les lignes liées à chaque parent (étapes de chaque voyage…). */
function children<P, C>(parents: P[], read: (parent: P) => Observable<C[]>): Observable<C[]> {
  return parents.length ? forkJoin(parents.map(read)).pipe(map((lists) => lists.flat())) : of([]);
}

/** Données du microservice Voyages, lues à travers le Gateway. */
@Injectable({ providedIn: 'root' })
export class TripsService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);
  private readonly changed = () => this.load();

  // Le backend nomme tous ses identifiants « id » et renvoie les objets liés ; les écrans utilisent leurs identifiants.
  readonly destinations = this.collection<Destination>('destinations', 'idDestination');
  readonly activities = this.collection<Activity>('activities', 'idActivity');

  readonly climates = this.collection<DestinationClimate>('destination-climates', 'idClimate',
    ({ destination, ...c }) => ({ ...c, idDestination: destination?.id }),
    ({ idDestination, ...c }) => ({ ...c, destination: link(idDestination) }));

  readonly trips = this.collection<Trip>('trips', 'idTrip',
    (t) => ({ ...t, userId: Number(t.userId) }),
    (t) => ({ ...t, userId: String(t.userId) }));

  readonly stops = this.collection<TripStop>('trip-stops', 'idStop',
    ({ trip, destination, ...s }) => ({ ...s, idTrip: trip?.id, idDestination: destination?.id }),
    ({ idTrip, idDestination, ...s }) => ({ ...s, trip: link(idTrip), destination: link(idDestination) }));

  readonly tripActivities = this.collection<TripActivity>('trip-activities', 'idTripActivity',
    ({ stop, activity, alternativePluie, ...a }) => ({
      ...a, heure: a.heure?.slice(0, 5), idStop: stop?.id, idActivity: activity?.id, alternativePluieId: alternativePluie?.id ?? null,
    }),
    ({ idStop, idActivity, alternativePluieId, ...a }) => ({
      ...a, stop: link(idStop), activity: link(idActivity), alternativePluie: link(alternativePluieId),
    }));

  readonly packingItems = this.collection<PackingItem>('packing-items', 'idItem',
    ({ trip, ...p }) => ({ ...p, idTrip: trip?.id }),
    ({ idTrip, ...p }) => ({ ...p, trip: link(idTrip) }));

  constructor() {
    this.load();
  }

  /** Mois classés du meilleur au moins bon par le backend. */
  bestPeriod(idDestination: string): Observable<DestinationClimate[]> {
    return this.http.get<DestinationClimate[]>(`${API_URL}/destinations/${idDestination}/best-period`);
  }

  load(): void {
    [this.destinations, this.climates, this.activities].forEach((c) => c.load());
    if (this.auth.isAdmin()) {
      [this.trips, this.stops, this.tripActivities, this.packingItems].forEach((c) => c.load());
    } else if (this.auth.isLoggedIn()) {
      this.loadMine();
    }
  }

  /** Un utilisateur lit seulement ses voyages : le backend refuse les listes complètes. */
  private loadMine(): void {
    this.trips.list().pipe(
      tap((trips) => this.trips.set(trips)),
      switchMap((trips) => forkJoin([
        children(trips, (t) => this.stops.list({ tripId: t.idTrip })),
        children(trips, (t) => this.packingItems.list({ tripId: t.idTrip })),
      ])),
      tap(([stops, items]) => {
        this.stops.set(stops);
        this.packingItems.set(items);
      }),
      switchMap(([stops]) => children(stops, (s) => this.tripActivities.list({ stopId: s.idStop }))),
    ).subscribe({ next: (activities) => this.tripActivities.set(activities), error: () => undefined });
  }

  destinationName(id: string): string {
    return this.destinations.find(id)?.nom ?? '—';
  }

  activityName(id: string | null): string {
    return this.activities.find(id)?.nom ?? '—';
  }

  stopsOf(idTrip: string): TripStop[] {
    return this.stops.all().filter((s) => s.idTrip === idTrip).sort((a, b) => a.ordre - b.ordre);
  }

  activitiesOf(idStop: string): TripActivity[] {
    return this.tripActivities.all().filter((a) => a.idStop === idStop);
  }

  packingOf(idTrip: string): PackingItem[] {
    return this.packingItems.all().filter((p) => p.idTrip === idTrip);
  }

  /** Compare le voyage aux prévisions (appel synchrone Voyages → Prévisions côté backend). */
  evaluate(idTrip: string): Observable<TripEvaluation> {
    return this.http.post<TripEvaluation>(`${API_URL}/trips/${idTrip}/evaluate-weather`, null).pipe(tap(this.changed));
  }

  /** Abris ouverts près des étapes (appel synchrone Voyages → Refuges côté backend). */
  nearbyShelters(idTrip: string): Observable<Shelter[]> {
    return this.http.get<Shelter[]>(`${API_URL}/trips/${idTrip}/nearby-shelters`);
  }

  /** Ajoute à la valise les objets utiles selon la météo et la destination. */
  preparePacking(idTrip: string): void {
    this.http.post(`${API_URL}/trips/${idTrip}/generate-packing-list`, null)
      .subscribe({ next: this.changed, error: () => undefined });
  }

  // Le backend ne supprime pas les éléments liés : on les retire d'abord, un par un, avant leur parent.

  removeStop(idStop: string): void {
    this.removeAll(this.stopPaths(idStop));
  }

  removeTrip(idTrip: string): void {
    this.removeAll([
      ...this.stopsOf(idTrip).flatMap((s) => this.stopPaths(s.idStop)),
      ...this.packingOf(idTrip).map((p) => `packing-items/${p.idItem}`),
      `trips/${idTrip}`,
    ]);
  }

  removeDestination(idDestination: string): void {
    this.removeAll([
      ...this.stops.all().filter((s) => s.idDestination === idDestination).flatMap((s) => this.stopPaths(s.idStop)),
      ...this.climates.all().filter((c) => c.idDestination === idDestination).map((c) => `destination-climates/${c.idClimate}`),
      `destinations/${idDestination}`,
    ]);
  }

  removeActivity(idActivity: string): void {
    this.removeAll([
      ...this.tripActivities.all().filter((a) => a.idActivity === idActivity).map((a) => `trip-activities/${a.idTripActivity}`),
      `activities/${idActivity}`,
    ]);
  }

  private stopPaths(idStop: string): string[] {
    return [...this.activitiesOf(idStop).map((a) => `trip-activities/${a.idTripActivity}`), `trip-stops/${idStop}`];
  }

  private removeAll(paths: string[]): void {
    concat(...paths.map((path) => this.http.delete(`${API_URL}/${path}`)))
      .subscribe({ complete: this.changed, error: this.changed });
  }

  private collection<T extends object>(
    path: string,
    idKey: keyof T & string,
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    fromApi: (json: any) => object = (json) => json,
    toApi: (item: T) => object = (item) => item,
  ): ApiCollection<T> {
    return new ApiCollection<T>(this.http, {
      url: `${API_URL}/${path}`, idKey, changed: this.changed,
      fromApi: ({ id, ...rest }) => ({ ...fromApi(rest), [idKey]: id }) as T,
      toApi: (item) => {
        const body: Record<string, unknown> = { ...toApi(item) };
        delete body[idKey];
        return body;
      },
    });
  }
}
