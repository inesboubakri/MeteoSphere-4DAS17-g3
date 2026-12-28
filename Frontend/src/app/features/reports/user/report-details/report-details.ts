import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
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
import { Comment, PHENOMENE_ICONS, TypeVote } from '../../models/report.models';
import { ReportsService } from '../../services/reports.service';

@Component({
  selector: 'app-report-details',
  imports: [ConfirmDialog, DatePipe, FormModal, Icon, LabelPipe, PageHeader, RouterLink, StatusBadge],
  templateUrl: './report-details.html',
  styleUrl: './report-details.css',
})
export class ReportDetails {
  protected readonly service = inject(ReportsService);
  protected readonly auth = inject(AuthService);
  readonly id = input<string>();

  protected readonly Vote = TypeVote;
  protected readonly zoneName = zoneName;
  protected readonly icons = PHENOMENE_ICONS;
  /** Avis de Prévisions sur ce signalement. */
  protected readonly verification = signal('');
  protected readonly form = signal<FormRequest | null>(null);
  protected readonly pendingDelete = signal<(() => void) | null>(null);

  protected readonly report = computed(() => this.service.reports.find(this.id()));
  protected readonly isMine = computed(() => this.report()?.userId === this.auth.userId());
  protected readonly photos = computed(() => this.service.photos.all().filter((p) => p.idReport === this.report()?.idReport));
  protected readonly comments = computed(() => this.service.comments.all().filter((c) => c.idReport === this.report()?.idReport));
  protected readonly myVote = computed(
    () => this.service.votes.all().find((v) => v.idReport === this.report()?.idReport && v.userId === this.auth.userId())?.valeur,
  );

  constructor() {
    effect((onCleanup) => {
      const id = Number(this.id());
      if (!id) return;
      this.service.open(id);
      const reading = this.service.verify(id).subscribe({ next: (v) => this.verification.set(v.resultat), error: () => undefined });
      onCleanup(() => reading.unsubscribe());
    });
  }

  protected vote(valeur: TypeVote): void {
    this.service.vote(this.report()!.idReport, valeur);
  }

  protected addPhoto(): void {
    this.form.set({
      title: 'Ajouter une photo',
      fields: [{ key: 'url', label: 'Nom ou adresse de la photo', type: 'text', required: true }],
      save: (value) => this.service.addPhoto(this.report()!.idReport, value['url']),
    });
  }

  protected editComment(comment?: Comment): void {
    this.form.set({
      title: comment ? 'Modifier mon commentaire' : 'Commenter',
      fields: [{ key: 'contenu', label: 'Commentaire', type: 'textarea', required: true }],
      value: comment,
      save: (value) =>
        comment
          ? this.service.comments.update(comment.idComment, value)
          : this.service.addComment(this.report()!.idReport, value['contenu']),
    });
  }

  protected deletePhoto(id: number): void {
    this.pendingDelete.set(() => this.service.photos.remove(id));
  }

  protected deleteComment(id: number): void {
    this.pendingDelete.set(() => this.service.comments.remove(id));
  }

  protected confirmDelete(): void {
    this.pendingDelete()?.();
    this.pendingDelete.set(null);
  }
}
