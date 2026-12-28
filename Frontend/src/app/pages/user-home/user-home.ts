import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, linkedSignal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { AirService } from '../../features/air/services/air.service';
import { AirScale } from '../../features/air/user/air-scale/air-scale';
import { TypePrevision } from '../../features/forecasts/models/forecast.models';
import { ForecastsService } from '../../features/forecasts/services/forecasts.service';
import { DaySky } from '../../features/forecasts/user/day-sky/day-sky';
import { TripsService } from '../../features/trips/services/trips.service';
import { Landscape } from '../../features/trips/user/landscape/landscape';
import { Icon } from '../../shared/components/icon/icon';
import { MapView } from '../../shared/components/map/map';
import { WeatherIcon } from '../../shared/components/weather-icon/weather-icon';
import { zoneName } from '../../shared/data/zones';

/** Accueil de l'utilisateur : sa ville, son air, son prochain voyage et les actions courantes. */
@Component({
  selector: 'app-user-home',
  imports: [AirScale, DatePipe, DaySky, DecimalPipe, Icon, Landscape, MapView, RouterLink, WeatherIcon],
  templateUrl: './user-home.html',
  styleUrl: './user-home.css',
})
export class UserHome {
  private readonly auth = inject(AuthService);
  protected readonly weather = inject(ForecastsService);
  private readonly air = inject(AirService);
  private readonly trips = inject(TripsService);

  /** La ville favorite à l'ouverture, puis celle choisie dans le ciel ou sur la carte. */
  protected readonly cityId = linkedSignal(
    () => this.weather.favouriteCity(this.auth.userId()) ?? this.weather.cities.all()[0]?.idCity ?? 0,
  );
  protected readonly city = computed(() => this.weather.cities.find(this.cityId()));
  protected readonly days = computed(() => this.weather.forecastsOf(this.cityId(), TypePrevision.JOURNALIERE).slice(0, 6));

  protected readonly markers = computed(() =>
    this.weather.cities.all().map((c) => {
      const forecast = this.weather.forecastsOf(c.idCity, TypePrevision.HORAIRE)[0];
      return {
        id: c.idCity, latitude: c.latitude, longitude: c.longitude, label: c.nom, text: `${c.nom} ${forecast ? Math.round(forecast.temperature) + '°' : ''}`,
        color: c.idCity === this.cityId() ? 'var(--orange)' : 'var(--blue)',
      };
    }),
  );

  /** Air de la ville choisie, sinon de Tunis. */
  protected readonly airQuality = computed(() => {
    const zones = this.air.zones.all();
    const zone = zones.find((z) => z.nom === zoneName(this.city()?.zoneId ?? '')) ?? zones.find((z) => z.nom === 'Tunis') ?? zones[0];
    return zone && { zone, qualite: this.air.qualite(zone.id) };
  });

  /** Voyage en cours ou prochain départ. */
  protected readonly nextTrip = computed(() => {
    const today = new Date().toLocaleDateString('sv');
    const trip = this.trips.trips.all()
      .filter((t) => t.userId === this.auth.userId() && t.dateFin >= today && t.statut !== 'ANNULE')
      .sort((a, b) => a.dateDebut.localeCompare(b.dateDebut))[0];
    return trip && { trip, type: this.trips.destinations.find(this.trips.stopsOf(trip.idTrip)[0]?.idDestination)?.type ?? 'VILLE' };
  });
}
