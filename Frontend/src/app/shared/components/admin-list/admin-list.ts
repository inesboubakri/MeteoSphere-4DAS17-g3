import { Component, computed, inject, input } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { Row, TableConfig } from '../../models/table-config';
import { DataTable } from '../data-table/data-table';
import { PageHeader } from '../page-header/page-header';

/** Liste d'administration : un onglet par tableau principal. Les liens placés dedans vont à côté du titre, le reste avant le tableau. */
@Component({
  selector: 'app-admin-list',
  imports: [DataTable, PageHeader],
  templateUrl: './admin-list.html',
  styleUrl: './admin-list.css',
})
export class AdminList {
  readonly heading = input('');
  readonly tables = input.required<TableConfig[]>();

  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly query = toSignal(this.route.queryParamMap);

  protected readonly current = computed(
    () => this.tables().find((t) => t.key === this.query()?.get('tab')) ?? this.tables()[0],
  );

  protected select(tab: string): void {
    this.router.navigate([], { relativeTo: this.route, queryParams: { tab } });
  }

  protected open(path: unknown[]): void {
    this.router.navigate(path, { relativeTo: this.route });
  }

  protected id(row: Row): unknown {
    return row[this.current().idKey];
  }
}
