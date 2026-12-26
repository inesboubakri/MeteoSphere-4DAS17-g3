import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, ElementRef, afterNextRender, computed, inject, input, signal, viewChild } from '@angular/core';

export interface ChartPoint {
  date: string;
  value: number;
}

const HEIGHT = 240;
const MARGIN = { top: 18, right: 16, bottom: 28, left: 48 };

/** Courbe d'une seule série dans le temps, avec un seuil et une lecture au survol ou au clavier. */
@Component({
  selector: 'app-line-chart',
  imports: [DatePipe, DecimalPipe],
  templateUrl: './line-chart.html',
  styleUrl: './line-chart.css',
})
export class LineChart {
  readonly points = input<ChartPoint[]>([]);
  readonly unit = input('');
  readonly label = input('');
  readonly threshold = input<number | undefined>(undefined);
  readonly thresholdLabel = input('Seuil');

  protected readonly height = HEIGHT;
  protected readonly margin = MARGIN;
  protected readonly width = signal(640);
  protected readonly active = signal<number | undefined>(undefined);
  private readonly box = viewChild.required<ElementRef<HTMLElement>>('box');

  /** Un seuil très haut écraserait la courbe : il est alors seulement écrit sous le graphique. */
  protected readonly showThreshold = computed(() => {
    const threshold = this.threshold();
    return threshold !== undefined && Math.max(...this.points().map((p) => p.value)) >= threshold / 2;
  });

  protected readonly ticks = computed(() => {
    const max = Math.max(...this.points().map((p) => p.value), this.showThreshold() ? this.threshold()! : 0) || 1;
    const rough = max / 4;
    const power = 10 ** Math.floor(Math.log10(rough));
    const step = [1, 2, 5, 10].map((n) => n * power).find((n) => n >= rough)!;
    return Array.from({ length: Math.ceil(max / step - 1e-9) + 1 }, (_, i) => Number((i * step).toPrecision(6)));
  });

  protected readonly coords = computed(() => {
    const times = this.points().map((p) => new Date(p.date).getTime());
    const [first, last] = [Math.min(...times), Math.max(...times)];
    const inner = this.width() - MARGIN.left - MARGIN.right;
    return this.points().map((point, i) => ({
      ...point,
      x: MARGIN.left + (last === first ? inner / 2 : ((times[i] - first) / (last - first)) * inner),
      y: this.y(point.value),
    }));
  });
  protected readonly path = computed(() => this.coords().map((p, i) => `${i ? 'L' : 'M'}${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' '));
  protected readonly current = computed(() => this.coords()[this.active() ?? -1]);
  /** Trois dates au plus sous l'axe : début, milieu, fin. */
  protected readonly dates = computed(() => {
    const coords = this.coords();
    if (coords.length < 2) return coords;
    const middle = coords.find((p) => p.x >= this.width() / 2 && p.x < this.width() - 130 && p.x > 130 + MARGIN.left);
    return [coords[0], ...(middle && this.width() > 460 ? [middle] : []), coords[coords.length - 1]];
  });

  constructor() {
    const destroyRef = inject(DestroyRef);
    afterNextRender(() => {
      if (typeof ResizeObserver === 'undefined') return;
      const observer = new ResizeObserver(([entry]) => this.width.set(Math.max(280, entry.contentRect.width)));
      observer.observe(this.box().nativeElement);
      destroyRef.onDestroy(() => observer.disconnect());
    });
  }

  protected y(value: number): number {
    const max = this.ticks().at(-1)!;
    return HEIGHT - MARGIN.bottom - (value / max) * (HEIGHT - MARGIN.top - MARGIN.bottom);
  }

  protected follow(event: PointerEvent): void {
    const x = event.clientX - this.box().nativeElement.getBoundingClientRect().left;
    let best = 0;
    this.coords().forEach((p, i, list) => {
      if (Math.abs(p.x - x) < Math.abs(list[best].x - x)) best = i;
    });
    this.active.set(best);
  }

  protected move(event: Event, step: number): void {
    event.preventDefault();
    const last = this.points().length - 1;
    this.active.update((i) => Math.min(last, Math.max(0, (i ?? last) + step)));
  }
}
