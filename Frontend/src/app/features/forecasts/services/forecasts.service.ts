import { Injectable, signal } from '@angular/core';
import { Collection } from '../../../shared/data/collection';
import {
  City, Forecast, ForecastAccuracy, ForecastCorrection, ForecastModel, TypePrevision, WeatherCondition,
} from '../models/forecast.models';

const CITIES: City[] = [
  { idCity: 1, nom: 'Tunis', pays: 'Tunisie', latitude: 36.8, longitude: 10.18, zoneId: 'TUN' },
  { idCity: 2, nom: 'Sfax', pays: 'Tunisie', latitude: 34.74, longitude: 10.76, zoneId: 'SFX' },
  { idCity: 3, nom: 'Bizerte', pays: 'Tunisie', latitude: 37.27, longitude: 9.87, zoneId: 'BIZ' },
  { idCity: 4, nom: 'Tozeur', pays: 'Tunisie', latitude: 33.92, longitude: 8.13, zoneId: 'TOZ' },
  { idCity: 5, nom: 'Sousse', pays: 'Tunisie', latitude: 35.83, longitude: 10.64, zoneId: 'SOU' },
  { idCity: 6, nom: 'Djerba', pays: 'Tunisie', latitude: 33.81, longitude: 10.85, zoneId: 'DJE' },
];

/** Prévisions fictives : des heures du 22/12 puis 5 jours, pour chaque ville. */
function mockForecasts(): Forecast[] {
  const list: Forecast[] = [];
  const add = (idCity: number, type: TypePrevision, dateCible: string, temperature: number) => {
    const index = list.length;
    list.push({
      idForecast: index + 1, idCity, idModel: 1, idCondition: (index % 3) + 1,
      dateEmission: '2026-12-22T06:00', dateCible, typePrevision: type, temperature,
      humidite: 55 + ((index * 7) % 35), vitesseVent: 8 + ((index * 3) % 25),
      pression: 1012 + (index % 8), precipitation: index % 3 === 2 ? 2.4 : 0,
    });
  };
  const base = [17, 19, 15, 21, 18, 20];
  CITIES.forEach((city, i) => {
    [['09', -2], ['14', 2], ['19', -1], ['23', -5]].forEach(([hour, delta]) =>
      add(city.idCity, TypePrevision.HORAIRE, `2026-12-22T${hour}:00`, base[i] + Number(delta)));
    [23, 24, 25, 26, 27, 28, 29].forEach((day, d) =>
      add(city.idCity, TypePrevision.JOURNALIERE, `2026-12-${day}T12:00`, base[i] + (d % 3) - 1));
  });
  return list;
}

/**
 * Données fictives en mémoire.
 * Futur gateway : http://localhost:8080/api/forecasts/**
 */
@Injectable({ providedIn: 'root' })
export class ForecastsService {
  readonly cities = new Collection<City>('idCity', CITIES);

  readonly conditions = new Collection<WeatherCondition>('idCondition', [
    { idCondition: 1, code: 'SUN', libelle: 'Ensoleillé', icone: '☀️' },
    { idCondition: 2, code: 'CLOUD', libelle: 'Nuageux', icone: '⛅' },
    { idCondition: 3, code: 'RAIN', libelle: 'Pluvieux', icone: '🌧️' },
  ]);

  readonly models = new Collection<ForecastModel>('idModel', [
    { idModel: 1, nom: 'Open-Meteo', version: '1.0', description: 'Modèle principal.' },
    { idModel: 2, nom: 'OpenWeatherMap', version: '2.5', description: 'Second modèle à comparer.' },
  ]);

  readonly forecasts = new Collection<Forecast>('idForecast', mockForecasts());

  readonly accuracies = new Collection<ForecastAccuracy>('idAccuracy', [
    { idAccuracy: 1, idModel: 1, dateEvaluation: '2026-12-21', cityId: 1, erreurMoyenne: 1.2, tauxPrecision: 91 },
    { idAccuracy: 2, idModel: 2, dateEvaluation: '2026-12-21', cityId: 1, erreurMoyenne: 1.9, tauxPrecision: 84 },
  ]);

  readonly corrections = new Collection<ForecastCorrection>('idCorrection', [
    { idCorrection: 1, cityId: 1, ecartTemperature: -0.6 },
    { idCorrection: 2, cityId: 2, ecartTemperature: 0.4 },
  ]);

  /** Ville favorite de chaque utilisateur (userId → idCity). */
  private readonly favourites = signal<Record<number, number>>({ 2: 1 });

  favouriteCity(userId: number): number | undefined {
    return this.favourites()[userId];
  }

  setFavouriteCity(userId: number, idCity: number): void {
    this.favourites.update((all) => ({ ...all, [userId]: idCity }));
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

  forecastsOf(idCity: number, type: TypePrevision): Forecast[] {
    return this.forecasts.all().filter((f) => f.idCity === idCity && f.typePrevision === type)
      .sort((a, b) => a.dateCible.localeCompare(b.dateCible));
  }

  /** Simule le recalcul de la précision. */
  recalculate(idAccuracy: number): void {
    const accuracy = this.accuracies.find(idAccuracy);
    if (!accuracy) return;
    const erreurMoyenne = Math.round(Math.max(0.3, accuracy.erreurMoyenne - 0.1) * 10) / 10;
    this.accuracies.update(idAccuracy, {
      erreurMoyenne, tauxPrecision: Math.min(99, accuracy.tauxPrecision + 1),
      dateEvaluation: new Date().toISOString().slice(0, 10),
    });
  }

  removeCity(idCity: number): void {
    this.forecasts.removeWhere((f) => f.idCity === idCity);
    this.accuracies.removeWhere((a) => a.cityId === idCity);
    this.corrections.removeWhere((c) => c.cityId === idCity);
    this.cities.remove(idCity);
  }

  removeModel(idModel: number): void {
    this.forecasts.removeWhere((f) => f.idModel === idModel);
    this.accuracies.removeWhere((a) => a.idModel === idModel);
    this.models.remove(idModel);
  }

  removeCondition(idCondition: number): void {
    this.forecasts.removeWhere((f) => f.idCondition === idCondition);
    this.conditions.remove(idCondition);
  }
}
