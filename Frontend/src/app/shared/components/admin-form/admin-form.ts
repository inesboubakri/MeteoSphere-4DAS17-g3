import { Component, computed, inject, input } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { Submission } from '../../data/submission';
import { Row, TableConfig } from '../../models/table-config';
import { EntityForm } from '../entity-form/entity-form';
import { PageHeader } from '../page-header/page-header';

/** Page d'ajout ou de modification. */
@Component({
  selector: 'app-admin-form',
  imports: [EntityForm, PageHeader],
  templateUrl: './admin-form.html',
  styleUrl: './admin-form.css',
})
export class AdminForm {
  readonly tables = input.required<TableConfig[]>();

  protected readonly submission = new Submission();
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly params = toSignal(this.route.paramMap);

  protected readonly table = computed(() => this.tables().find((t) => t.key === this.params()?.get('entity')));
  protected readonly id = computed(() => this.params()?.get('id'));
  protected readonly item = computed(() => {
    const table = this.table();
    return table?.rows().find((row) => String(row[table.idKey]) === this.id());
  });
  /** Vrai si le rôle a le droit d'ajouter (sans id) ou de modifier (avec id). */
  protected readonly allowed = computed(() => (this.id() ? !!this.table()?.update && !!this.item() : !!this.table()?.create));

  protected save(value: Row): void {
    const row = this.item();
    const result = row ? this.table()?.update?.(row, value) : this.table()?.create?.(value);
    this.submission.send(result, () => this.back());
  }

  protected back(): void {
    this.router.navigate([this.id() ? '../../..' : '../..'], { relativeTo: this.route, queryParams: { tab: this.table()?.key } });
  }
}
