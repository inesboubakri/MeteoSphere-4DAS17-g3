import { Component, computed, input } from '@angular/core';

/** Codes du microservice Prévisions et emojis d'Ingestion → dessin. */
export const WEATHER_KINDS: Record<string, string> = {
  SUN: 'sun', CLOUD: 'partly', RAIN: 'rain', STORM: 'storm', SNOW: 'snow', FOG: 'fog',
  '☀️': 'sun', '🌤️': 'partly', '⛅': 'partly', '☁️': 'cloud', '🌧️': 'rain', '⛈️': 'storm', '❄️': 'snow', '🌫️': 'fog',
};

/** Icône météo dessinée. Sa taille suit la taille du texte ; un code inconnu s'affiche tel quel. */
@Component({
  selector: 'app-weather-icon',
  templateUrl: './weather-icon.html',
  styleUrl: './weather-icon.css',
})
export class WeatherIcon {
  readonly code = input<string | undefined>('');
  /** La lune remplace le soleil. */
  readonly night = input(false);
  protected readonly kind = computed(() => WEATHER_KINDS[this.code() ?? '']);
}
