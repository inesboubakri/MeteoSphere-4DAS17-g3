import { Component, DestroyRef, ElementRef, afterNextRender, effect, inject, input, output, signal, viewChild } from '@angular/core';
import * as L from 'leaflet';

export interface MapPoint {
  latitude: number;
  longitude: number;
}

export interface MapMarker extends MapPoint {
  label: string;
  /** Texte court affiché sur la carte (par exemple « 21° »). */
  text?: string;
  /** Couleur de fond (variable CSS) ; orange par défaut. */
  color?: string;
  /** Identifiant rendu par markerClicked. */
  id?: number;
}

@Component({
  selector: 'app-map',
  templateUrl: './map.html',
  styleUrl: './map.css',
})
export class MapView {
  readonly markers = input<MapMarker[]>([]);
  readonly height = input(320);
  readonly zoom = input(6);
  /** Tunisie par défaut. */
  readonly center = input<MapPoint>({ latitude: 35.2, longitude: 9.8 });
  /** Montre que la carte réagit au clic. */
  readonly clickable = input(false);
  readonly pointClicked = output<MapPoint>();
  readonly markerClicked = output<MapMarker>();

  private readonly container = viewChild.required<ElementRef<HTMLDivElement>>('container');
  private readonly map = signal<L.Map | null>(null);
  private readonly layer = L.layerGroup();

  constructor() {
    afterNextRender(() => {
      const map = L.map(this.container().nativeElement, { minZoom: 2, worldCopyJump: true });
      L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { attribution: '© OpenStreetMap' }).addTo(map);
      this.layer.addTo(map);
      map.on('click', (event) => {
        const { lat, lng } = event.latlng.wrap();
        if (this.clickable() && Math.abs(lat) <= 90) {
          this.pointClicked.emit({ latitude: Number(lat.toFixed(4)), longitude: Number(lng.toFixed(4)) });
        }
      });
      this.map.set(map);
    });

    effect(() => {
      const { latitude, longitude } = this.center();
      this.map()?.setView([latitude, longitude], this.zoom());
    });

    effect(() => {
      const markers = this.markers();
      if (!this.map()) return;
      this.layer.clearLayers();
      for (const marker of markers) {
        const icon = L.divIcon({ className: '', html: this.pin(marker), iconSize: [0, 0] });
        const popup = document.createElement('span');
        popup.textContent = marker.label;
        L.marker([marker.latitude, marker.longitude], { icon, title: marker.label, alt: marker.label })
          .bindPopup(popup)
          .on('click', () => this.markerClicked.emit(marker))
          .addTo(this.layer);
      }
    });

    inject(DestroyRef).onDestroy(() => this.map()?.remove());
  }

  private pin({ text = '', color = 'var(--orange)' }: MapMarker): HTMLElement {
    const element = document.createElement('span');
    element.textContent = text;
    element.style.cssText =
      'display:inline-block;transform:translate(-50%,-50%);min-width:18px;min-height:18px;padding:2px 6px;' +
      `border-radius:999px;background:${color};color:var(--white);border:2px solid var(--white);` +
      'font:600 12px sans-serif;white-space:nowrap;box-shadow:var(--shadow)';
    return element;
  }
}
