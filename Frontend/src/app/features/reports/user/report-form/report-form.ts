import { Component, computed, inject, input } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { EntityForm } from '../../../../shared/components/entity-form/entity-form';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { Row } from '../../../../shared/models/table-config';
import { StatutSignalement } from '../../models/report.models';
import { REPORT_FIELDS } from '../../reports.fields';
import { ReportsService } from '../../services/reports.service';

@Component({
  selector: 'app-report-form',
  imports: [EntityForm, PageHeader],
  templateUrl: './report-form.html',
  styleUrl: './report-form.css',
})
export class ReportForm {
  private readonly service = inject(ReportsService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  readonly id = input<string>();
  protected readonly fields = REPORT_FIELDS;

  protected readonly report = computed(() => {
    const report = this.service.reports.find(this.id());
    return report?.userId === this.auth.userId() ? report : undefined;
  });

  protected save(value: Row): void {
    const current = this.report();
    if (current) {
      this.service.reports.update(current.idReport, value);
    } else {
      this.service.reports.add({
        ...value, userId: this.auth.userId(), statut: StatutSignalement.EN_ATTENTE, scoreFiabilite: 50,
        dateCreation: new Date().toISOString().slice(0, 16),
      });
    }
    this.back();
  }

  protected back(): void {
    this.router.navigateByUrl('/app/signalements');
  }
}
