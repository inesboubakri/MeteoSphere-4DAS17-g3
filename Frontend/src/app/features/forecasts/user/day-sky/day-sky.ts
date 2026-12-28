import { DecimalPipe } from '@angular/common';
import { Component, DestroyRef, computed, inject, model, signal } from '@angular/core';
import { Icon } from '../../../../shared/components/icon/icon';
import { Sky } from '../../../../shared/components/sky/sky';
import { hourText, sunAt } from '../../../../shared/components/sky/sun';
import { WeatherIcon } from '../../../../shared/components/weather-icon/weather-icon';
import { Forecast, TypePrevision } from '../../models/forecast.models';
import { ForecastsService } from '../../services/forecasts.service';

/** Durée de « Voir la journée », en millisecondes. */
const PLAY_TIME = 11_000;
/** La vague occupe toute la largeur ; les heures commencent et finissent un peu avant le bord (en %). */
const EDGE = 5;

/** Valeur entre deux heures, sur la même courbe que le dessin. */
export function valueAt(values: number[], position: number): number {
  if (values.length < 2) return values[0] ?? 0;
  const i = Math.min(Math.max(0, Math.floor(position)), values.length - 2);
  const t = position - i;
  const [from, first, second, to] = bezier(values, i);
  return (1 - t) ** 3 * from + 3 * (1 - t) ** 2 * t * first + 3 * (1 - t) * t ** 2 * second + t ** 3 * to;
}

/** Points de contrôle entre l'heure i et la suivante (courbe de Catmull-Rom). */
function bezier(values: number[], i: number): [number, number, number, number] {
  const [from, to] = [values[i], values[i + 1]];
  const before = values[i - 1] ?? 2 * from - to;
  const after = values[i + 2] ?? 2 * to - from;
  return [from, from + (to - before) / 6, to - (after - from) / 6, to];
}

/**
 * Le ciel d'une ville sur 24 heures. La vague est la courbe des températures ;
 * faire glisser la barque change l'heure, donc la lumière, le temps et les chiffres.
 */
@Component({
  selector: 'app-day-sky',
  imports: [DecimalPipe, Icon, Sky, WeatherIcon],
  templateUrl: './day-sky.html',
  styleUrl: './day-sky.css',
})
export class DaySky {
  protected readonly service = inject(ForecastsService);
  readonly cityId = model(0);

  protected readonly city = computed(() => this.service.cities.find(this.cityId()));
  protected readonly cities = computed(() =>
    this.service.cities.all().map((city) => ({ city, now: this.service.forecastsOf(city.idCity, TypePrevision.HORAIRE)[0] as Forecast | undefined })),
  );
  /** Une prévision par heure, même si deux modèles donnent la même heure. */
  protected readonly hours = computed(() =>
    this.service.forecastsOf(this.cityId(), TypePrevision.HORAIRE)
      .filter((forecast, i, all) => all[i - 1]?.dateCible !== forecast.dateCible)
      .slice(0, 25),
  );
  private readonly last = computed(() => Math.max(1, this.hours().length - 1));

  /** Heure montrée : 0 = maintenant, 24 = demain à la même heure. La barque rejoint la cible en douceur. */
  protected readonly position = signal(0);
  protected readonly target = signal(0);
  protected readonly playing = signal(false);
  private frame = 0;

  protected readonly current = computed(() => this.hours()[Math.min(Math.round(this.position()), this.last())]);
  protected readonly condition = computed(() => (this.current() ? this.service.conditionOf(this.current()) : undefined));
  protected readonly temperature = computed(() => Math.round(valueAt(this.hours().map((h) => h.temperature), this.position())));
  protected readonly wind = computed(() => valueAt(this.hours().map((h) => h.vitesseVent), this.position()));
  /** Température ressentie, estimation simple. */
  protected readonly feelsLike = computed(() =>
    Math.round(this.temperature() + ((this.current()?.humidite ?? 60) - 60) / 20 - (this.wind() - 10) / 10),
  );

  protected readonly moment = computed(() => {
    const start = this.hours()[0];
    return start ? new Date(new Date(start.dateCible).getTime() + this.position() * 3_600_000) : new Date();
  });
  protected readonly sun = computed(() => {
    const { sunrise, sunset } = this.sunOf(this.moment());
    return { sunrise: hourText(sunrise), sunset: hourText(sunset) };
  });
  protected readonly when = computed(() => {
    const forecast = this.current();
    if (!forecast || this.position() < 0.5) return 'Maintenant';
    const date = new Date(forecast.dateCible);
    return `${date.getDate() === new Date().getDate() ? 'Aujourd’hui' : 'Demain'}, ${date.getHours()} h`;
  });

  private readonly heights = computed(() => {
    const values = this.hours().map((h) => h.temperature);
    const [min, max] = [Math.min(...values), Math.max(...values)];
    // Au moins 6° d'écart : une journée stable garde une mer calme.
    const span = Math.max(6, max - min);
    return values.map((v) => 68 - ((v - (min + max) / 2) / span) * 56);
  });
  /** Bord de la vague dans un dessin de 1000 × 200. */
  protected readonly crest = computed(() => {
    const y = this.heights();
    if (y.length < 2) return 'M0 68L1000 68';
    const x = (i: number) => (this.leftOf(i) * 10).toFixed(1);
    const curves = y.slice(1).map((to, i) => {
      const [, first, second] = bezier(y, i);
      return `C${x(i + 1 / 3)} ${first.toFixed(1)} ${x(i + 2 / 3)} ${second.toFixed(1)} ${x(i + 1)} ${to.toFixed(1)}`;
    });
    return `M0 ${y[0].toFixed(1)}L${x(0)} ${y[0].toFixed(1)}${curves.join('')}L1000 ${y.at(-1)!.toFixed(1)}`;
  });
  protected readonly boat = computed(() => {
    const y = this.heights();
    const slope = valueAt(y, Math.min(this.last(), this.position() + 0.3)) - valueAt(y, Math.max(0, this.position() - 0.3));
    return { left: this.leftOf(this.position()), top: valueAt(y, this.position()) / 2, tilt: Math.max(-13, Math.min(13, slope * 2.2)) };
  });
  /** Repères sous la vague, toutes les trois heures. */
  protected readonly marks = computed(() =>
    this.hours()
      .map((forecast, i) => ({
        i, left: this.leftOf(i), hour: new Date(forecast.dateCible).getHours(), temperature: forecast.temperature,
        code: this.service.conditionOf(forecast)?.code, icon: this.service.conditionOf(forecast)?.icone,
        night: this.sunOf(new Date(forecast.dateCible)).elevation < -1,
      }))
      .filter(({ i }) => i % 3 === 0),
  );

  constructor() {
    inject(DestroyRef).onDestroy(() => cancelAnimationFrame(this.frame));
  }

  protected choose(idCity: number): void {
    this.cityId.set(idCity);
  }

  /** Clic ou glissement sur la vague. */
  protected drag(event: PointerEvent): void {
    if (event.type === 'pointerdown') (event.currentTarget as HTMLElement).setPointerCapture(event.pointerId);
    else if (!event.buttons) return;
    const box = (event.currentTarget as HTMLElement).getBoundingClientRect();
    const percent = ((event.clientX - box.left) / box.width) * 100;
    this.goTo(((percent - EDGE) / (100 - 2 * EDGE)) * this.last());
  }

  protected goTo(position: number): void {
    this.playing.set(false);
    this.target.set(Math.min(this.last(), Math.max(0, position)));
    this.run(() => {
      const distance = this.target() - this.position();
      const arrived = Math.abs(distance) < 0.01 || matchMedia('(prefers-reduced-motion: reduce)').matches;
      this.position.set(arrived ? this.target() : this.position() + distance * 0.16);
      return !arrived;
    });
  }

  /** Fait passer les 24 heures ; un deuxième clic arrête. */
  protected play(): void {
    if (this.playing()) return this.goTo(this.position());
    const from = this.position() > this.last() - 0.5 ? 0 : this.position();
    const start = performance.now();
    this.playing.set(true);
    this.run(() => {
      this.position.set(Math.min(this.last(), from + ((performance.now() - start) / PLAY_TIME) * this.last()));
      this.target.set(this.position());
      const moving = this.position() < this.last();
      this.playing.set(moving);
      return moving;
    });
  }

  /** Répète une étape à chaque image de l'écran, tant qu'elle renvoie vrai. */
  private run(step: () => boolean): void {
    cancelAnimationFrame(this.frame);
    const next = () => {
      if (step()) this.frame = requestAnimationFrame(next);
    };
    next();
  }

  private leftOf(position: number): number {
    return EDGE + (position / this.last()) * (100 - 2 * EDGE);
  }

  private sunOf(date: Date) {
    return sunAt(date, this.city()?.latitude ?? 36.8, this.city()?.longitude ?? 10.18);
  }
}
