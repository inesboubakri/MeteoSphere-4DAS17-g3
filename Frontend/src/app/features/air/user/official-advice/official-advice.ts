import { Component, computed, inject, signal } from '@angular/core';
import { AuthService } from '../../../../core/auth/auth.service';
import { toLabel } from '../../../../shared/models/table-config';
import { ConseilOfficiel, StatutConseil } from '../../models/air.models';
import { AirService } from '../../services/air.service';

/** Conseils du CDC et de MyHealthfinder pour le profil de l'utilisateur. Rien ne s'affiche sans profil. */
@Component({
  selector: 'app-official-advice',
  templateUrl: './official-advice.html',
  styleUrl: './official-advice.css',
})
export class OfficialAdvice {
  private readonly service = inject(AirService);
  private readonly auth = inject(AuthService);
  protected readonly ouvert = signal(false);

  /** Un groupe par raison : « Asthmatique », « Femme enceinte »… */
  protected readonly groupes = computed(() => {
    const groupes = new Map<string, ConseilOfficiel[]>();
    for (const conseil of this.auth.isAdmin() ? [] : this.service.officiels.all()) {
      const raison = toLabel(conseil.profil ?? conseil.situation);
      groupes.set(raison, [...(groupes.get(raison) ?? []), conseil]);
    }
    return [...groupes].map(([raison, conseils]) => ({ raison, conseils, source: conseils[0].source, url: conseils[0].url,
      nonVerifie: conseils.some((c) => c.statut === StatutConseil.A_VERIFIER) }));
  });
  protected readonly reste = computed(() => this.groupes().some((g) => g.conseils.length > 3));
}
