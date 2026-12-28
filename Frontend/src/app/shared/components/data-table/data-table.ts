import { Component, computed, input, linkedSignal, output, signal } from '@angular/core';
import { Submission } from '../../data/submission';
import { Column, Row, TableConfig } from '../../models/table-config';
import { CellPipe } from '../../pipes/cell.pipe';
import { ConfirmDialog } from '../confirm-dialog/confirm-dialog';
import { EntityForm } from '../entity-form/entity-form';
import { Icon } from '../icon/icon';
import { InfoCard } from '../info-card/info-card';
import { Modal } from '../modal/modal';
import { StatusBadge } from '../status-badge/status-badge';

/** Lignes par page : plus dans une page dédiée que dans un sous-tableau. */
const PAGE_SIZE = 5;
const ROUTED_PAGE_SIZE = 10;

/**
 * Tableau partagé : recherche, tri, pagination, actions et lignes dépliables.
 * Avec [routed]="true", les boutons Ajouter / Voir / Modifier émettent un
 * événement (pages dédiées) ; sinon une fenêtre modale s'ouvre.
 */
@Component({
  selector: 'app-data-table',
  imports: [CellPipe, ConfirmDialog, EntityForm, Icon, InfoCard, Modal, StatusBadge],
  templateUrl: './data-table.html',
  styleUrl: './data-table.css',
})
export class DataTable {
  readonly config = input.required<TableConfig>();
  readonly routed = input(false);
  readonly added = output<void>();
  readonly viewed = output<Row>();
  readonly edited = output<Row>();

  // Remis à zéro quand on change de tableau (onglet).
  private readonly tableKey = computed(() => this.config().key);
  protected readonly search = linkedSignal({ source: this.tableKey, computation: () => '' });
  protected readonly sort = linkedSignal({ source: this.tableKey, computation: () => ({ key: '', asc: true }) });
  protected readonly page = linkedSignal({ source: this.tableKey, computation: () => 0 });
  protected readonly expanded = linkedSignal({ source: this.tableKey, computation: () => new Set<unknown>() });

  /** undefined : fermé ; null : ajout ; une ligne : modification. */
  protected readonly editing = signal<Row | null | undefined>(undefined);
  protected readonly submission = new Submission();
  protected readonly viewing = signal<Row | undefined>(undefined);
  protected readonly deleting = signal<Row | undefined>(undefined);

  protected readonly formFields = computed(() => {
    const { fields, createFields } = this.config();
    return (this.editing() ? fields : (createFields ?? fields)) ?? [];
  });

  protected readonly filtered = computed(() => {
    const { columns, rows } = this.config();
    const term = this.search().trim().toLowerCase();
    const cell = new CellPipe();
    let list = rows().filter((row) => !term || columns.some((c) => cell.transform(row, c).toLowerCase().includes(term)));

    const column = columns.find((c) => c.key === this.sort().key);
    if (column) {
      const read = (row: Row) => (column.value ? column.value(row) : row[column.key]) ?? '';
      const direction = this.sort().asc ? 1 : -1;
      list = [...list].sort((a, b) => direction * String(read(a)).localeCompare(String(read(b)), 'fr', { numeric: true }));
    }
    return list;
  });

  private readonly pageSize = computed(() => (this.routed() ? ROUTED_PAGE_SIZE : PAGE_SIZE));
  protected readonly pageCount = computed(() => Math.max(1, Math.ceil(this.filtered().length / this.pageSize())));
  protected readonly currentPage = computed(() => Math.min(this.page(), this.pageCount() - 1));
  protected readonly pageRows = computed(() => {
    const start = this.currentPage() * this.pageSize();
    return this.filtered().slice(start, start + this.pageSize());
  });

  /** Sous-tableaux des lignes dépliées (calculés une seule fois par changement). */
  protected readonly childTables = computed(() => {
    const { children, idKey } = this.config();
    const map = new Map<unknown, TableConfig[]>();
    for (const row of this.pageRows()) {
      if (children && this.expanded().has(row[idKey])) {
        map.set(row[idKey], children(row));
      }
    }
    return map;
  });

  protected toggleSort(column: Column): void {
    this.sort.update((s) => ({ key: column.key, asc: s.key === column.key ? !s.asc : true }));
  }

  protected toggle(row: Row): void {
    const id = row[this.config().idKey];
    this.expanded.update((set) => {
      const next = new Set(set);
      if (!next.delete(id)) next.add(id);
      return next;
    });
  }

  protected setSearch(text: string): void {
    this.search.set(text);
    this.page.set(0);
  }

  protected add(): void {
    this.submission.reset();
    if (this.routed()) this.added.emit();
    else this.editing.set(null);
  }

  protected view(row: Row): void {
    if (this.routed()) this.viewed.emit(row);
    else this.viewing.set(row);
  }

  protected edit(row: Row): void {
    this.submission.reset();
    if (this.routed()) this.edited.emit(row);
    else this.editing.set(row);
  }

  protected save(value: Row): void {
    const row = this.editing();
    const result = row ? this.config().update?.(row, value) : this.config().create?.(value);
    this.submission.send(result, () => this.editing.set(undefined));
  }

  protected confirmDelete(): void {
    const row = this.deleting();
    if (row) this.config().remove?.(row);
    this.deleting.set(undefined);
  }
}
