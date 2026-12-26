import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { API_URL } from '../../../core/http/api';
import { ApiCollection } from '../../../shared/data/api-collection';
import {
  City, Consensus, Forecast, ForecastAccuracy, ForecastCorrection, ForecastModel, TypePrevision, WeatherCondition,
} from '../models/forecast.models';

/** Date locale au format du backend : 2026-12-25T14:00. */
function localIso(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

const FAVOURITES = 'meteosphere.favourites';

function readFavourites(): Record<number, number> {
  try {
    return JSON.parse(localStorage.getItem(FAVOURITES) ?? '{}');
  } catch {
    return {};
  }
}

/** Données du microservice Prévisions, lues à travers le Gateway. */
@Injectable({ providedIn: 'root' })
export class ForecastsService {
  private readonly http = inject(HttpClient);
  private readonly changed = () => this.load();
  private readonly auth = inject(AuthService);

  readonly cities = this.collection<City>('cities', 'idCity');
  readonly conditions = this.collection<WeatherCondition>('weather-conditions', 'idCondition');
  readonly models = this.collection<ForecastModel>('forecast-models', 'idModel');
  readonly corrections = this.collection<ForecastCorrection>('forecast-corrections', 'idCorrection');

  // Le backend renvoie les objets liés (city, forecastModel…) ; les écrans utilisent leurs identifiants.
  readonly forecasts = new ApiCollection<Forecast>(this.http, {
    url: `${API_URL}/forecasts`, idKey: 'idForecast', changed: this.changed,
    fromApi: ({ city, forecastModel, weatherCondition, ...f }) => ({
      ...f,
      idCity: city?.idCity, idModel: forecastModel?.idModel, idCondition: weatherCondition?.idCondition,
      dateEmission: f.dateEmission?.slice(0, 16), dateCible: f.dateCible?.slice(0, 16) ?? '',
    }),
    toApi: ({ idCity, idModel, idCondition, ...f }) => ({
      ...f,
      city: idCity ? { idCity } : null,
      forecastModel: idModel ? { idModel } : null,
      weatherCondition: idCondition ? { idCondition } : null,
    }),
  });

  readonly accuracies = new ApiCollection<ForecastAccuracy>(this.http, {
    url: `${API_URL}/forecast-accuracies`, idKey: 'idAccuracy', changed: this.changed,
    fromApi: ({ forecastModel, ...a }) => ({ ...a, idModel: forecastModel?.idModel }),
  });

  /** Ville favorite de chaque utilisateur (userId → idCity), gardée dans ce navigateur. */
  private readonly favourites = signal<Record<number, number>>(readFavourites());

  constructor() {
    this.load();
  }

  load(): void {
    [this.cities, this.conditions, this.forecasts].forEach((c) => c.load());
    if (this.auth.isAdmin()) {
      [this.models, this.corrections, this.accuracies].forEach((c) => c.load());
    }
  }

  favouriteCity(userId: number): number | undefined {
    return this.favourites()[userId];
  }

  setFavouriteCity(userId: number, idCity: number): void {
    this.favourites.update((all) => ({ ...all, [userId]: idCity }));
    localStorage.setItem(FAVOURITES, JSON.stringify(this.favourites()));
  }

  cityName(id: number): string {
    return this.cities.find(id)?.nom ?? '—';
  }

  modelName(id: number): string {
    return this.models.find(id)?.nom ?? '—';
  }

  conditionOf(forecast: Forecast): WeatherCondition | undefined {
    return this.conditions.find(forecast.idCondition);
  }

  /** Prévisions à venir d'une ville, avec la température corrigée : l'heure en cours et après, ou dès demain. */
  forecastsOf(idCity: number, type: TypePrevision): Forecast[] {
    const now = new Date();
    const from = type === TypePrevision.HORAIRE
      ? localIso(new Date(now.getFullYear(), now.getMonth(), now.getDate(), now.getHours()))
      : localIso(new Date(now.getFullYear(), now.getMonth(), now.getDate() + 1));
    return this.forecasts.all()
      .filter((f) => f.idCity === idCity && f.typePrevision === type && f.dateCible >= from)
      .map((f) => ({ ...f, temperature: f.temperatureCorrigee ?? f.temperature }))
      .sort((a, b) => a.dateCible.localeCompare(b.dateCible));
  }

  /** Compare les prévisions du modèle aux mesures d'Ingestion (appel synchrone côté backend). */
  recalculate(cityId: number, modelId: number): void {
    this.http.post(`${API_URL}/forecast-accuracies/recalculate`, null, { params: { cityId, modelId } })
      .subscribe({ next: this.changed, error: () => undefined });
  }

  /** Demande au backend les prévisions réelles d'Open-Meteo pour cette ville (fait aussi toutes les heures). */
  importer(cityId: number): void {
    this.http.post(`${API_URL}/forecasts/import`, null, { params: { cityId } })
      .subscribe({ next: this.changed, error: () => undefined });
  }

  consensus(idForecast: number): Observable<Consensus> {
    return this.http.get<Consensus>(`${API_URL}/forecasts/${idForecast}/consensus`);
  }

  ask(question: string, cityId: number | undefined, historique: { parAssistant: boolean; texte: string }[]): Observable<{ texte: string; parIa: boolean }> {
    return this.http.post<{ texte: string; parIa: boolean }>(`${API_URL}/weather-assistant`, { question, cityId, historique });
  }

  private collection<T extends object>(path: string, idKey: keyof T & string): ApiCollection<T> {
    return new ApiCollection<T>(this.http, { url: `${API_URL}/${path}`, idKey, changed: this.changed });
  }
}
