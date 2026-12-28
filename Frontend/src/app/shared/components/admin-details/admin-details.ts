import { Component, computed, inject, input } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TableConfig } from '../../models/table-config';
import { DataTable } from '../data-table/data-table';
import { Icon } from '../icon/icon';
import { InfoCard } from '../info-card/info-card';
import { PageHeader } from '../page-header/page-header';

/** Fiche d'un élément avec ses sous-tableaux. */
@Component({
  selector: 'app-admin-details',
  imports: [DataTable, Icon, InfoCard, PageHeader, RouterLink],
  templateUrl: './admin-details.html',
  styleUrl: './admin-details.css',
})
export class AdminDetails {
  readonly tables = input.required<TableConfig[]>();

  private readonly params = toSignal(inject(ActivatedRoute).paramMap);

  protected readonly table = computed(() => this.tables().find((t) => t.key === this.params()?.get('entity')));
  protected readonly id = computed(() => this.params()?.get('id'));
  protected readonly item = computed(() => {
    const table = this.table();
    return table?.rows().find((row) => String(row[table.idKey]) === this.id());
  });
  protected readonly children = computed(() => {
    const item = this.item();
    return item ? (this.table()?.children?.(item) ?? []) : [];
  });
}
