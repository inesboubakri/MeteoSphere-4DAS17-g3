import { HttpClient } from '@angular/common/http';
import { signal } from '@angular/core';
import { Observable, map } from 'rxjs';

export interface ApiCollectionOptions<T> {
  url: string;
  idKey: keyof T & string;
  /** Appelé après chaque création, modification ou suppression réussie. */
  changed: () => void;
  /** Paramètres ajoutés à chaque lecture. */
  params?: Record<string, string>;
  /** Conversion entre le JSON du backend et le modèle du front. */
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  fromApi?: (json: any) => T;
  toApi?: (item: T) => object;
}

/** Mêmes opérations que Collection (shared), mais les données viennent du backend. */
export class ApiCollection<T extends object> {
  private readonly data = signal<T[]>([]);
  /** Vrai après la première lecture réussie. */
  readonly loaded = signal(false);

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
    // message d'erreur affiché par l'intercepteur
    this.list().subscribe({ next: (list) => this.set(list), error: () => undefined });
  }

  /** Lit les lignes sans les garder, par exemple celles d'un seul voyage. */
  list(params: Record<string, string> = {}, url = this.options.url): Observable<T[]> {
    const { fromApi } = this.options;
    return this.http.get<T[] | { content: T[] }>(url, { params: { ...this.options.params, ...params } }).pipe(
      // Signalements répond page par page : les lignes sont alors dans « content »
      map((json) => (Array.isArray(json) ? json : json.content)),
      map((list) => (fromApi ? list.map(fromApi) : list)),
    );
  }

  set(list: T[]): void {
    this.data.set(list);
    this.loaded.set(true);
  }

  add(value: object): void {
    this.http.post(this.options.url, this.body(value as T)).subscribe({ next: this.options.changed, error: () => undefined });
  }

  /** Le backend attend l'objet complet (PUT). */
  update(id: unknown, changes: object): void {
    const body = this.body({ ...this.find(id), ...changes } as T);
    this.http.put(`${this.options.url}/${id}`, body).subscribe({ next: this.options.changed, error: () => undefined });
  }

  remove(id: unknown): void {
    this.http.delete(`${this.options.url}/${id}`).subscribe({ next: this.options.changed, error: () => undefined });
  }

  private body(item: T): object {
    return this.options.toApi ? this.options.toApi(item) : item;
  }
}
