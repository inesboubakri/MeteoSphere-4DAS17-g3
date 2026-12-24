import { HttpClient } from '@angular/common/http';
import { signal } from '@angular/core';

/** Mêmes opérations que Collection, mais les données viennent du backend. */
export class HttpCollection<T extends { id: number }> {
  private readonly data = signal<T[]>([]);

  constructor(
    private readonly http: HttpClient,
    private readonly url: string,
    /** Appelé après chaque création, modification ou suppression. */
    private readonly changed: () => void,
  ) {}

  /** Lecture réactive de toutes les lignes. */
  all(): T[] {
    return this.data();
  }

  set(list: T[]): void {
    this.data.set(list);
  }

  load(): void {
    this.http.get<T[]>(this.url).subscribe({ next: (list) => this.data.set(list), error: () => this.data.set([]) });
  }

  find(id: unknown): T | undefined {
    // Les identifiants venant de l'URL sont des chaînes : on compare en texte.
    return this.data().find((item) => String(item.id) === String(id));
  }

  add(value: object): void {
    this.http.post(this.url, value).subscribe({ next: this.changed, error: () => undefined });
  }

  /** Le backend attend l'objet complet (PUT). */
  update(id: unknown, changes: object): void {
    this.http.put(`${this.url}/${id}`, { ...this.find(id), ...changes }).subscribe({ next: this.changed, error: () => undefined });
  }

  remove(id: unknown): void {
    this.http.delete(`${this.url}/${id}`).subscribe({ next: this.changed, error: () => undefined });
  }
}
