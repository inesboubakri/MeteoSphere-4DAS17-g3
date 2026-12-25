import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { signal } from '@angular/core';

export interface ApiCollectionOptions<T> {
  url: string;
  idKey: keyof T & string;
  /** Appelé après chaque création, modification ou suppression réussie. */
  changed: () => void;
  failed: (error: HttpErrorResponse) => void;
  /** Conversion entre le JSON du backend et le modèle du front. */
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  fromApi?: (json: any) => T;
  toApi?: (item: T) => object;
}

/** Mêmes opérations que Collection (shared), mais les données viennent du backend. */
export class ApiCollection<T extends object> {
  private readonly data = signal<T[]>([]);

  constructor(
    private readonly http: HttpClient,
    private readonly options: ApiCollectionOptions<T>,
  ) {}

  /** Lecture réactive de toutes les lignes. */
  all(): T[] {
    return this.data();
  }

  find(id: unknown): T | undefined {
    // Les identifiants venant de l'URL sont des chaînes : on compare en texte.
    return this.data().find((item) => String(item[this.options.idKey]) === String(id));
  }

  load(): void {
    const { url, fromApi, failed } = this.options;
    this.http.get<T[]>(url).subscribe({
      next: (list) => this.data.set(fromApi ? list.map(fromApi) : list),
      error: failed,
    });
  }

  add(value: object): void {
    this.http.post(this.options.url, this.body(value as T)).subscribe({ next: this.options.changed, error: this.options.failed });
  }

  /** Le backend attend l'objet complet (PUT). */
  update(id: unknown, changes: object): void {
    const body = this.body({ ...this.find(id), ...changes } as T);
    this.http.put(`${this.options.url}/${id}`, body).subscribe({ next: this.options.changed, error: this.options.failed });
  }

  remove(id: unknown): void {
    this.http.delete(`${this.options.url}/${id}`).subscribe({ next: this.options.changed, error: this.options.failed });
  }

  private body(item: T): object {
    return this.options.toApi ? this.options.toApi(item) : item;
  }
}
