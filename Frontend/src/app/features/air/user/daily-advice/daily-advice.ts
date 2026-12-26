import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { ConseilDuJour, raisons } from '../../models/air.models';

/** Conseils pour le niveau actuel : ceux de tout le monde, puis ceux qui dépendent de la personne. */
@Component({
  selector: 'app-daily-advice',
  imports: [LabelPipe, RouterLink, StatusBadge],
  templateUrl: './daily-advice.html',
  styleUrl: './daily-advice.css',
})
export class DailyAdvice {
  readonly conseil = input<ConseilDuJour | undefined>(undefined);
  private readonly messages = computed(() => (this.conseil()?.messages ?? []).map((m) => ({ ...m, raisons: raisons(m, m.polluant) })));
  protected readonly generaux = computed(() => this.messages().filter((m) => !m.raisons.length));
  protected readonly personnels = computed(() => this.messages().filter((m) => m.raisons.length));
  protected readonly sources = computed(() => [...new Set(this.messages().map((m) => m.source).filter((s) => !!s))]);
}
