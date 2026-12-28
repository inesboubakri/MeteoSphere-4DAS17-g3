import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { ConfirmDialog } from '../../../../shared/components/confirm-dialog/confirm-dialog';
import { FormModal } from '../../../../shared/components/form-modal/form-modal';
import { Icon } from '../../../../shared/components/icon/icon';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { zoneName } from '../../../../shared/data/zones';
import { FormRequest } from '../../../../shared/models/table-config';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { NotificationSubscription, PHENOMENE_ICONS, TypeBadge } from '../../models/report.models';
import { SUBSCRIPTION_FIELDS } from '../../reports.fields';
import { ReportsService } from '../../services/reports.service';

/** Mes signalements, mes badges, mes abonnements, et ceux de la communauté. */
@Component({
  selector: 'app-report-list',
  imports: [ConfirmDialog, DatePipe, FormModal, Icon, LabelPipe, PageHeader, RouterLink, StatusBadge],
  templateUrl: './report-list.html',
  styleUrl: './report-list.css',
})
export class ReportList {
  protected readonly service = inject(ReportsService);
  protected readonly zoneName = zoneName;
  protected readonly icons = PHENOMENE_ICONS;
  private readonly auth = inject(AuthService);

  protected readonly form = signal<FormRequest | null>(null);
  protected readonly pendingDelete = signal<(() => void) | null>(null);

  protected readonly mine = computed(() => this.service.reports.all().filter((r) => r.userId === this.auth.userId()));
  protected readonly others = computed(() => this.service.reports.all().filter((r) => r.userId !== this.auth.userId()));
  /** Les trois badges, gagnés ou non. */
  protected readonly badges = computed(() =>
    Object.values(TypeBadge).map((type) => ({ type, badge: this.service.badges.all().find((b) => b.userId === this.auth.userId() && b.type === type) })),
  );
  protected readonly subscriptions = computed(() =>
    this.service.subscriptions.all().filter((s) => s.userId === this.auth.userId()),
  );

  protected editSubscription(subscription?: NotificationSubscription): void {
    this.form.set({
      title: subscription ? 'Modifier l’abonnement' : 'Nouvel abonnement',
      fields: SUBSCRIPTION_FIELDS,
      value: subscription,
      save: (value) =>
        subscription
          ? this.service.subscriptions.update(subscription.idSubscription, value)
          : this.service.subscriptions.add(value),
    });
  }

  protected deleteReport(idReport: number): void {
    this.pendingDelete.set(() => this.service.reports.remove(idReport));
  }

  protected deleteSubscription(id: number): void {
    this.pendingDelete.set(() => this.service.subscriptions.remove(id));
  }

  protected confirmDelete(): void {
    this.pendingDelete()?.();
    this.pendingDelete.set(null);
  }
}
