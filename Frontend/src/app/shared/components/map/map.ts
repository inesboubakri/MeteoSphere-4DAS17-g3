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
  /** Couleur de fond (variable CSS) ; bleu par défaut. */
  color?: string;
  /** Onde autour du repère, pour attirer l'œil sur un danger. */
  pulse?: boolean;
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
  /** Hauteur en pixels ; null : la page la choisit en CSS. */
  readonly height = input<number | null>(320);
  readonly zoom = input(6);
  /** Tunisie par défaut. */
  readonly center = input<MapPoint>({ latitude: 35.3, longitude: 9.8 });
  /** Endroit à montrer de près : la carte s'y déplace et ouvre sa bulle. */
  readonly focus = input<MapPoint | undefined>(undefined);
  /** Montre que la carte réagit au clic. */
  readonly clickable = input(false);
  readonly pointClicked = output<MapPoint>();
  readonly markerClicked = output<MapMarker>();

  private readonly container = viewChild.required<ElementRef<HTMLDivElement>>('container');
  private readonly map = signal<L.Map | null>(null);
  private readonly layer = L.layerGroup();
  private placed = false;

  constructor() {
    afterNextRender(() => {
      // La molette fait défiler la page ; elle zoome seulement après un clic sur la carte.
      const map = L.map(this.container().nativeElement, { minZoom: 2, worldCopyJump: true, scrollWheelZoom: false });
      map.on('focus', () => map.scrollWheelZoom.enable()).on('blur', () => map.scrollWheelZoom.disable());
      // Fond « OSM France » : noms des villes en français.
      L.tileLayer('https://{s}.tile.openstreetmap.fr/osmfr/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '© <a href="https://www.openstreetmap.fr" target="_blank" rel="noopener">OpenStreetMap France</a>, contributeurs <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener">OpenStreetMap</a>',
      }).addTo(map);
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
      const focus = this.focus();
      const { latitude, longitude } = focus ?? this.center();
      const map = this.map();
      if (!map) return;
      // Vue du pays (7 au plus) : une petite carte recule pour le montrer en entier.
      const country = this.zoom() > 7 ? Infinity : map.getBoundsZoom([[33.1, 8.2], [37.4, 11.2]]);
      const zoom = focus ? Math.max(10, this.zoom()) : Math.min(this.zoom(), country);
      // Première vue directe, puis déplacement animé.
      if (this.placed) map.flyTo([latitude, longitude], zoom, { duration: 0.9 });
      else map.setView([latitude, longitude], zoom);
      this.placed = true;
      if (focus) map.once('moveend', () => this.markerAt(focus)?.openPopup());
    });

    effect(() => {
      const markers = this.markers();
      if (!this.map()) return;
      this.layer.clearLayers();
      for (const marker of markers) {
        const icon = L.divIcon({ className: '', html: this.pin(marker), iconSize: [0, 0] });
        const popup = document.createElement('span');
        popup.textContent = marker.label;
        L.marker([marker.latitude, marker.longitude], { icon, title: marker.label, alt: marker.label, zIndexOffset: marker.text ? 1000 : 0 })
          .bindPopup(popup)
          .on('click', () => this.markerClicked.emit(marker))
          .addTo(this.layer);
      }
    });

    inject(DestroyRef).onDestroy(() => this.map()?.remove());
  }

  private markerAt({ latitude, longitude }: MapPoint): L.Marker | undefined {
    return (this.layer.getLayers() as L.Marker[]).find((marker) => marker.getLatLng().equals([latitude, longitude]));
  }

  /** Repère dessiné par la classe « pin » de styles.css. */
  private pin({ text = '', color = 'var(--blue)', pulse }: MapMarker): HTMLElement {
    const element = document.createElement('span');
    element.className = pulse ? 'pin pulse' : 'pin';
    element.textContent = text;
    element.style.setProperty('--pin', color);
    return element;
  }
}
