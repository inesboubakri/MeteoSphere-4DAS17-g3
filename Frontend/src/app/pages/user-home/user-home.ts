import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { AirService } from '../../features/air/services/air.service';
import { City, Forecast, TypePrevision } from '../../features/forecasts/models/forecast.models';
import { ForecastsService } from '../../features/forecasts/services/forecasts.service';
import { MapView } from '../../shared/components/map/map';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';

const MOMENTS = ['Matin', 'Après-midi', 'Soir', 'Nuit'];

@Component({
  selector: 'app-user-home',
  imports: [MapView, RouterLink, StatusBadge],
  templateUrl: './user-home.html',
  styleUrl: './user-home.css',
})
export class UserHome {
  private readonly auth = inject(AuthService);
  protected readonly weather = inject(ForecastsService);
  protected readonly air = inject(AirService);

  /** Valeur fictive : la visibilité n'est pas dans le diagramme de classes. */
  protected readonly visibility = 4.3;

  protected readonly city = computed<City | undefined>(() => {
    const cities = this.weather.cities.all();
    return cities.find((c) => c.idCity === this.weather.favouriteCity(this.auth.userId())) ?? cities[0];
  });
  private readonly hourly = computed(() => this.weather.forecastsOf(this.city()?.idCity ?? 0, TypePrevision.HORAIRE));
  protected readonly now = computed<Forecast | undefined>(() => this.hourly()[0]);
  /** Température ressentie, estimation simple. */
  protected readonly feelsLike = computed(() => {
    const now = this.now();
    return now ? Math.round(now.temperature + (now.humidite - 60) / 20 - (now.vitesseVent - 10) / 10) : 0;
  });
  protected readonly moments = computed(() =>
    this.hourly().slice(0, 4).map((forecast, i) => ({ label: MOMENTS[i], forecast })),
  );
  protected readonly tomorrow = computed(
    () => this.weather.forecastsOf(this.city()?.idCity ?? 0, TypePrevision.JOURNALIERE)[0],
  );
  protected readonly otherCities = computed(() =>
    this.weather.cities.all()
      .filter((c) => c.idCity !== this.city()?.idCity)
      .slice(0, 2)
      .map((city) => ({ city, forecast: this.weather.forecastsOf(city.idCity, TypePrevision.HORAIRE)[0] })),
  );
  protected readonly markers = computed(() =>
    this.weather.cities.all().map((c) => {
      const forecast = this.weather.forecastsOf(c.idCity, TypePrevision.HORAIRE)[0];
      return { latitude: c.latitude, longitude: c.longitude, label: c.nom, text: forecast ? `${forecast.temperature}°` : '' };
    }),
  );
  /** Qualité de l'air à Tunis, sinon de la première zone. */
  protected readonly airQuality = computed(() => {
    const zones = this.air.zones.all();
    const zone = zones.find((z) => z.nom === 'Tunis') ?? zones[0];
    return zone ? { zone, qualite: this.air.qualite(zone.id) } : undefined;
  });
}
