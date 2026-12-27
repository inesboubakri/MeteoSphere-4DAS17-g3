import { Component, DestroyRef, ElementRef, afterNextRender, effect, inject, input, signal, viewChild } from '@angular/core';
import * as L from 'leaflet';

export interface MapMarker {
  latitude: number;
  longitude: number;
  label: string;
  /** Texte court affiché sur la carte (par exemple « 21° »). */
  text?: string;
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

  private readonly container = viewChild.required<ElementRef<HTMLDivElement>>('container');
  private readonly map = signal<L.Map | null>(null);
  private readonly layer = L.layerGroup();

  constructor() {
    afterNextRender(() => {
      // Centré sur la Tunisie.
      const map = L.map(this.container().nativeElement).setView([35.2, 9.8], this.zoom());
      L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { attribution: '© OpenStreetMap' }).addTo(map);
      this.layer.addTo(map);
      this.map.set(map);
    });

    effect(() => {
      const markers = this.markers();
      if (!this.map()) return;
      this.layer.clearLayers();
      for (const marker of markers) {
        const icon = L.divIcon({ className: '', html: this.pin(marker.text), iconSize: [0, 0] });
        const popup = document.createElement('span');
        popup.textContent = marker.label;
        L.marker([marker.latitude, marker.longitude], { icon, title: marker.label }).bindPopup(popup).addTo(this.layer);
      }
    });

    inject(DestroyRef).onDestroy(() => this.map()?.remove());
  }

  private pin(text = ''): HTMLElement {
    const element = document.createElement('span');
    element.textContent = text;
    element.style.cssText =
      'display:inline-block;transform:translate(-50%,-50%);min-width:14px;min-height:14px;padding:2px 6px;' +
      'border-radius:999px;background:var(--orange);color:var(--white);border:2px solid var(--white);' +
      'font:600 12px sans-serif;white-space:nowrap;box-shadow:var(--shadow)';
    return element;
  }
}
