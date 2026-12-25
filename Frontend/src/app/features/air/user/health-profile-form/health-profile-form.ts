import { Component, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { DataTable } from '../../../../shared/components/data-table/data-table';
import { EntityForm } from '../../../../shared/components/entity-form/entity-form';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { FieldConfig, Row, enumOptions } from '../../../../shared/models/table-config';
import { linkedPollutants } from '../../linked-pollutants.table';
import { ProfilSante } from '../../models/air.models';
import { AirService } from '../../services/air.service';

@Component({
  selector: 'app-health-profile-form',
  imports: [DataTable, EntityForm, PageHeader],
  templateUrl: './health-profile-form.html',
  styleUrl: './health-profile-form.css',
})
export class HealthProfileForm {
  private readonly service = inject(AirService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly fields: FieldConfig[] = [
    { key: 'profil', label: 'Mon profil', type: 'select', required: true, options: enumOptions(ProfilSante) },
  ];
  protected readonly profile = computed(() => this.service.profiles.all().find((p) => p.userId === this.auth.userId()));
  /** Disponible quand le profil existe : affecter ou désaffecter un polluant. */
  protected readonly watched = computed(() => {
    const profile = this.profile();
    return profile && linkedPollutants(this.service, 'sensitivity-caches', profile, 'Polluants surveillés');
  });

  protected save(value: Row): void {
    const profile = this.profile();
    if (profile) this.service.profiles.update(profile.id, value);
    else this.service.profiles.add({ ...value, userId: this.auth.userId() });
    this.back();
  }

  protected back(): void {
    this.router.navigateByUrl('/app/air');
  }
}
