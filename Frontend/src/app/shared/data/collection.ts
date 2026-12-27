import { signal } from '@angular/core';

/** Petite « table » en mémoire avec les opérations CRUD. Les données repartent à zéro au rechargement. */
export class Collection<T extends object> {
  private readonly data;
  private readonly textIds: boolean;
  private counter = 1000;

  constructor(
    private readonly idKey: keyof T & string,
    initial: T[],
  ) {
    this.data = signal<T[]>(initial);
    this.textIds = typeof initial[0]?.[idKey] === 'string';
  }

  /** Lecture réactive de toutes les lignes. */
  all(): T[] {
    return this.data();
  }

  /** Remplace le contenu après une réponse de l'API. */
  setAll(items: T[]): void {
    this.data.set(items ?? []);
  }

  find(id: unknown): T | undefined {
    // Les identifiants venant de l'URL sont des chaînes : on compare en texte.
    return this.data().find((item) => String(item[this.idKey]) === String(id));
  }

  add(value: object): T {
    this.counter++;
    const id = this.textIds ? `id-${this.counter}` : this.counter;
    const item = { ...value, [this.idKey]: id } as T;
    this.data.update((list) => [...list, item]);
    return item;
  }

  update(id: unknown, changes: object): void {
    this.data.update((list) =>
      list.map((item) => (String(item[this.idKey]) === String(id) ? { ...item, ...changes } : item)),
    );
  }

  remove(id: unknown): void {
    this.removeWhere((item) => String(item[this.idKey]) === String(id));
  }

  removeWhere(predicate: (item: T) => boolean): void {
    this.data.update((list) => list.filter((item) => !predicate(item)));
  }
}
