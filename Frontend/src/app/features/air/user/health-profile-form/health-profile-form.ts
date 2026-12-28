import { Component, computed, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { DataTable } from '../../../../shared/components/data-table/data-table';
import { EntityForm } from '../../../../shared/components/entity-form/entity-form';
import { Icon } from '../../../../shared/components/icon/icon';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { Submission } from '../../../../shared/data/submission';
import { FieldConfig, Row, enumOptions } from '../../../../shared/models/table-config';
import { linkedPollutants } from '../../linked-pollutants.table';
import { ProfilSante, SituationSante } from '../../models/air.models';
import { AirService } from '../../services/air.service';

@Component({
  selector: 'app-health-profile-form',
  imports: [DataTable, EntityForm, Icon, PageHeader, RouterLink],
  templateUrl: './health-profile-form.html',
  styleUrl: './health-profile-form.css',
})
export class HealthProfileForm {
  private readonly service = inject(AirService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly submission = new Submission();
  protected readonly fields: FieldConfig[] = [
    { key: 'profil', label: 'Mon profil', type: 'select', required: true, options: enumOptions(ProfilSante) },
    {
      key: 'age', label: 'Mon âge', type: 'number', required: true, min: 0, max: 120, integer: true, hint: 'Pour des conseils adaptés à votre âge.',
      check: (age, form) => {
        if (form['profil'] === ProfilSante.ENFANT && age >= 18) return 'Le profil « Enfant » s’arrête à 17 ans.';
        if (form['profil'] === ProfilSante.ADULTE_SAIN && age < 18) return 'Le profil « Adulte sain » commence à 18 ans.';
        if (form['profil'] === ProfilSante.PERSONNE_AGEE && age < 60) return 'Le profil « Personne âgée » commence à 60 ans.';
        return null;
      },
    },
    {
      key: 'situations', label: 'Ma situation (facultatif)', type: 'checklist', options: enumOptions(SituationSante),
      check: (situations: SituationSante[], { age }) => {
        if (age === null) return null;
        if (situations.includes(SituationSante.FEMME_ENCEINTE) && (age < 12 || age > 60)) return '« Femme enceinte » ne correspond pas à cet âge.';
        if (situations.includes(SituationSante.TRAVAIL_DEHORS) && age < 16) return '« Travail dehors » est possible à partir de 16 ans.';
        return null;
      },
    },
  ];
  protected readonly profile = computed(() => this.service.profiles.all().find((p) => p.userId === this.auth.userId()));
  /** Le formulaire attend le profil existant pour être déjà rempli. */
  protected readonly loaded = this.service.profiles.loaded;
  /** Disponible quand le profil existe : affecter ou désaffecter un polluant. */
  protected readonly watched = computed(() => {
    const profile = this.profile();
    return profile && linkedPollutants(this.service, 'sensitivity-caches', profile, 'Polluants surveillés');
  });

  protected save(value: Row): void {
    const profile = this.profile();
    const result = profile ? this.service.profiles.update(profile.id, value) : this.service.profiles.add({ ...value, userId: this.auth.userId() });
    this.submission.send(result, () => this.back());
  }

  protected back(): void {
    this.router.navigateByUrl('/app/air');
  }
}
