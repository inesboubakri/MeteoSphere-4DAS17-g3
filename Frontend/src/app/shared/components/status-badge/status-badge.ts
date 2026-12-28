import { Component, computed, input } from '@angular/core';
import { LabelPipe } from '../../pipes/label.pipe';

const GOOD = ['BON', 'VERT', 'SUCCES', 'VALIDE', 'RESOLU', 'RESOLUE', 'TERMINE', 'TERMINEE', 'EN_LIGNE', 'ACCEPTEE', 'ENVOYE', 'VERIFIE'];
const WARNING = ['MOYEN', 'JAUNE', 'EN_COURS', 'EN_ATTENTE', 'PROPOSEE', 'MOYENNE', 'MODEREE', 'EN_MAINTENANCE', 'A_VERIFIER'];
const HIGH = ['MAUVAIS', 'ORANGE'];
const BAD = ['TRES_MAUVAIS', 'DANGEREUX', 'ROUGE', 'ECHEC', 'REJETE', 'ANNULE', 'ANNULEE', 'HORS_LIGNE', 'CRITIQUE', 'FORTE'];

@Component({
  selector: 'app-status-badge',
  imports: [LabelPipe],
  templateUrl: './status-badge.html',
  styleUrl: './status-badge.css',
})
export class StatusBadge {
  readonly status = input<unknown>('');

  protected readonly tone = computed(() => {
    const value = String(this.status());
    if (GOOD.includes(value)) return 'good';
    if (WARNING.includes(value)) return 'warning';
    if (HIGH.includes(value)) return 'high';
    if (BAD.includes(value)) return 'bad';
    return 'neutral';
  });
}
