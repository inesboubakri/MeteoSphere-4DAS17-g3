import { HttpClient } from '@angular/common/http';
import { signal } from '@angular/core';
import { Observable, ReplaySubject, tap } from 'rxjs';

/** Mêmes opérations que Collection, mais les données viennent du backend. */
export class HttpCollection<T extends { id: number }> {
  private readonly data = signal<T[]>([]);
  /** Vrai après la première lecture réussie. */
  readonly loaded = signal(false);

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
    this.loaded.set(true);
  }

  load(): void {
    this.http.get<T[]>(this.url).subscribe({ next: (list) => this.set(list), error: () => this.data.set([]) });
  }

  find(id: unknown): T | undefined {
    // Les identifiants venant de l'URL sont des chaînes : on compare en texte.
    return this.data().find((item) => String(item.id) === String(id));
  }

  /** La requête part tout de suite ; le résultat sert à fermer le formulaire ou à montrer les erreurs. */
  add(value: object): Observable<unknown> {
    return this.send(this.http.post(this.url, value));
  }

  /** Le backend attend l'objet complet (PUT). */
  update(id: unknown, changes: object): Observable<unknown> {
    return this.send(this.http.put(`${this.url}/${id}`, { ...this.find(id), ...changes }));
  }

  remove(id: unknown): Observable<unknown> {
    return this.send(this.http.delete(`${this.url}/${id}`));
  }

  private send(request: Observable<unknown>): Observable<unknown> {
    const result = new ReplaySubject<unknown>(1);
    request.pipe(tap(this.changed)).subscribe(result);
    return result;
  }
}
