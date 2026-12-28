import { Component, ElementRef, computed, effect, inject, input } from '@angular/core';
import { hourOf, sunAt } from './sun';

/** Couleurs du paysage selon la hauteur du soleil (en degrés) : nuit, heure bleue, horizon, soleil bas, plein jour. */
const LIGHTS: { at: number; colors: Record<string, string> }[] = [
  { at: -13, colors: { top: '#0a1433', mid: '#152557', low: '#2c4382', far: '#1b2c5c', sea1: '#1d376d', sea2: '#0c1a3f', wall: '#6f7fb1', wall2: '#515f93', door: '#254b94', glass: '#ffd27a', land: '#17254d', leaf: '#1e3355', cloud: '#43538a', wave1: '#1b3a7c', wave2: '#0a1536', glow: '#dfe8ff' } },
  { at: -5, colors: { top: '#1d2f70', mid: '#4d5299', low: '#c07f9c', far: '#3b457a', sea1: '#5c6299', sea2: '#1f3270', wall: '#a7a5cd', wall2: '#7c7bae', door: '#2b56a3', glass: '#ffcf72', land: '#2c3863', leaf: '#2f4563', cloud: '#8b80b3', wave1: '#33489a', wave2: '#121f52', glow: '#ffc9a3' } },
  { at: 1, colors: { top: '#3560b4', mid: '#b98bb0', low: '#ffb574', far: '#77709a', sea1: '#cf9496', sea2: '#37508f', wall: '#f8d7c3', wall2: '#d3a7ab', door: '#2c62b3', glass: '#ffcb78', land: '#5b6680', leaf: '#4b6570', cloud: '#f6bda8', wave1: '#4567b6', wave2: '#1b2f72', glow: '#ffb35c' } },
  { at: 10, colors: { top: '#2b78d0', mid: '#8dbdec', low: '#ffe0b0', far: '#8ea8ca', sea1: '#7fb1d8', sea2: '#2b70b4', wall: '#fff3e2', wall2: '#ead2bd', door: '#1f68c4', glass: '#5a8dc0', land: '#87a273', leaf: '#5b8a60', cloud: '#fff1e0', wave1: '#2a74cb', wave2: '#113f8a', glow: '#ffd27d' } },
  { at: 28, colors: { top: '#1a6cd3', mid: '#5aa5ee', low: '#cde8fc', far: '#82a8cf', sea1: '#4c9bdb', sea2: '#1a66b4', wall: '#ffffff', wall2: '#dce8f6', door: '#1a66cf', glass: '#4a7db8', land: '#80b06e', leaf: '#4d9059', cloud: '#ffffff', wave1: '#1f70d0', wave2: '#0e4396', glow: '#ffe08a' } },
];

/** Ce que chaque temps change : nuages (0 à 1), voile gris (0 à 1), et ce qui tombe. */
const WEATHERS: Record<string, { clouds: number; veil: number; falling?: 'rain' | 'snow'; storm?: boolean; fog?: boolean }> = {
  SUN: { clouds: 0.25, veil: 0 },
  CLOUD: { clouds: 0.95, veil: 0.12 },
  RAIN: { clouds: 1, veil: 0.5, falling: 'rain' },
  STORM: { clouds: 1, veil: 0.72, falling: 'rain', storm: true },
  SNOW: { clouds: 1, veil: 0.35, falling: 'snow' },
  FOG: { clouds: 0.6, veil: 0.4, fog: true },
};

/** Village vu de la mer, de l'arrière vers l'avant. Ouvertures : m = moucharabieh, w = petite fenêtre, d = porte. */
const HOUSES = [
  { x: 1498, y: 640, w: 122, h: 250, shade: true, holes: [['m', 22, 40], ['m', 74, 40], ['w', 30, 122], ['w', 80, 122]] },
  { x: 1392, y: 640, w: 116, h: 178, shade: false, holes: [['m', 44, 44], ['w', 18, 58], ['w', 84, 58]] },
  { x: 1254, y: 660, w: 112, h: 138, shade: true, holes: [['w', 24, 34], ['w', 74, 34]] },
  { x: 1158, y: 700, w: 116, h: 118, shade: false, dome: true, holes: [['w', 26, 34], ['w', 78, 34], ['d', 47, 0]] },
  { x: 1424, y: 730, w: 104, h: 172, shade: true, holes: [['m', 18, 34], ['w', 70, 44]] },
  { x: 1302, y: 730, w: 134, h: 140, shade: false, holes: [['m', 18, 30], ['w', 98, 40], ['d', 58, 0]] },
  { x: 1516, y: 740, w: 104, h: 196, shade: false, holes: [['m', 34, 40], ['w', 20, 118], ['w', 66, 118]] },
  { x: 1064, y: 770, w: 112, h: 92, shade: true, holes: [['w', 24, 26], ['d', 66, 0]] },
  { x: 1196, y: 800, w: 128, h: 122, shade: true, holes: [['m', 20, 28], ['w', 88, 36]] },
  { x: 1344, y: 820, w: 132, h: 130, shade: false, holes: [['w', 22, 32], ['m', 84, 28], ['d', 50, 0]] },
  { x: 1480, y: 830, w: 140, h: 150, shade: true, holes: [['m', 26, 32], ['m', 84, 32]] },
] as const;

/** Fleurs de bougainvillier qui tombent des terrasses : x, y, rayon. */
const FLOWERS = [
  [1300, 596, 12], [1316, 590, 13], [1333, 592, 11], [1349, 588, 12], [1365, 592, 10], [1303, 613, 12], [1318, 608, 12], [1336, 606, 10],
  [1302, 631, 11], [1314, 626, 10], [1304, 648, 9], [1311, 641, 8], [1352, 602, 8], [1306, 662, 6], [1380, 590, 7],
  [1484, 682, 12], [1500, 676, 13], [1518, 680, 12], [1536, 675, 12], [1553, 679, 11], [1570, 674, 12], [1588, 679, 11], [1604, 675, 12],
  [1487, 700, 11], [1503, 696, 11], [1522, 696, 10], [1540, 692, 9], [1486, 717, 9], [1498, 712, 8], [1590, 695, 9], [1604, 692, 10],
];
const PINKS = ['#d6377c', '#e75a9a', '#b92366', '#f28bb9', 'var(--leaf)'];

/**
 * Paysage de Sidi Bou Saïd : le soleil, les couleurs et le temps suivent la date, le lieu et la météo.
 * Le contenu placé entre les balises s'affiche devant.
 */
@Component({
  selector: 'app-sky',
  templateUrl: './sky.html',
  styleUrl: './sky.css',
  // Sur l'élément lui-même : le contenu placé devant profite aussi des couleurs du moment.
  host: { '[style]': 'vars()' },
})
export class Sky {
  readonly date = input(new Date());
  /** Tunis par défaut. */
  readonly latitude = input(36.8);
  readonly longitude = input(10.18);
  /** Code du temps : SUN, CLOUD, RAIN, STORM, SNOW ou FOG. */
  readonly code = input('CLOUD');
  /** Vent en km/h : il pousse les nuages. */
  readonly wind = input(12);

  protected readonly houses = HOUSES;
  protected readonly flowers = FLOWERS.map(([x, y, r], i) => ({ x, y, r, color: PINKS[i % PINKS.length] }));
  protected readonly weather = computed(() => WEATHERS[this.code()] ?? WEATHERS['CLOUD']);

  protected readonly vars = computed(() => {
    const { elevation, sunrise, sunset } = sunAt(this.date(), this.latitude(), this.longitude());
    const next = LIGHTS.findIndex((light) => light.at > elevation);
    const to = LIGHTS[next === -1 ? LIGHTS.length - 1 : next];
    const from = LIGHTS[Math.max(0, next === -1 ? LIGHTS.length - 1 : next - 1)];
    const part = to === from ? 0 : ((elevation - from.at) / (to.at - from.at)) * 100;

    const hour = hourOf(this.date());
    const day = (hour - sunrise) / (sunset - sunrise);
    const night = ((hour - sunset + 24) % 24) / (24 - sunset + sunrise);
    const { clouds, veil } = this.weather();
    return {
      ...Object.fromEntries(Object.keys(from.colors).map((key) =>
        [`--${key}`, `color-mix(in oklab, ${from.colors[key]}, ${to.colors[key]} ${part.toFixed(1)}%)`])),
      '--sun-x': day, '--sun-y': Math.sin(Math.PI * Math.min(1.2, Math.max(-0.2, day))),
      '--moon-x': night, '--moon-y': Math.sin(Math.PI * Math.min(1, night)),
      '--stars': Math.min(1, Math.max(0, (-elevation - 2) / 8)) * (1 - veil),
      '--low-sun': Math.max(0, 1 - Math.abs(elevation - 3) / 16),
      '--clouds': clouds, '--veil': veil,
      // Le soleil disparaît sous la pluie et l'orage
      '--sunny': Math.min(1, 1.2 - veil * 1.7),
    };
  });

  constructor() {
    const host: HTMLElement = inject(ElementRef).nativeElement;
    // Changer la vitesse, et non la durée, évite un saut des nuages.
    effect(() => {
      const speed = 0.5 + this.wind() / 25;
      host.getAnimations?.({ subtree: true }).forEach((animation) => {
        if (animation instanceof CSSAnimation && animation.animationName.endsWith('drift')) animation.playbackRate = speed;
      });
    });
  }
}
