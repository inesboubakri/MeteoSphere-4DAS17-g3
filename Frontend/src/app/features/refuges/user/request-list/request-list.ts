import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { ConfirmDialog } from '../../../../shared/components/confirm-dialog/confirm-dialog';
import { FormModal } from '../../../../shared/components/form-modal/form-modal';
import { Icon } from '../../../../shared/components/icon/icon';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { FormRequest } from '../../../../shared/models/table-config';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { AIDE_ICONS, StatutAide, StatutMission } from '../../models/refuge.models';
import { ZONE_FIELD, zoneName } from '../../../../shared/data/zones';
import { RefugesService } from '../../services/refuges.service';

/** Mes demandes, mon inscription de volontaire et mes missions. */
@Component({
  selector: 'app-request-list',
  imports: [ConfirmDialog, DatePipe, FormModal, Icon, LabelPipe, PageHeader, RouterLink, StatusBadge],
  templateUrl: './request-list.html',
  styleUrl: './request-list.css',
})
export class RequestList {
  protected readonly service = inject(RefugesService);
  private readonly auth = inject(AuthService);

  protected readonly zoneName = zoneName;
  protected readonly icons = AIDE_ICONS;
  protected readonly Aide = StatutAide;
  protected readonly Etat = StatutMission;
  protected readonly form = signal<FormRequest | null>(null);
  protected readonly withdrawing = signal(false);

  protected readonly requests = computed(() => this.service.requests.all().filter((r) => r.userId === this.auth.userId()));
  protected readonly volunteer = computed(() => this.service.volunteers.all().find((v) => v.userId === this.auth.userId()));
  protected readonly missions = computed(() => {
    const me = this.volunteer();
    return me ? this.service.missions.all().filter((m) => m.idVolunteer === me.idVolunteer) : [];
  });

  protected cancel(idRequest: number): void {
    this.service.requests.update(idRequest, { statut: StatutAide.ANNULEE });
  }

  protected editVolunteer(): void {
    const me = this.volunteer();
    this.form.set({
      title: me ? 'Mon profil volontaire' : 'Devenir volontaire',
      fields: [
        ZONE_FIELD,
        { key: 'competences', label: 'Compétences', type: 'text', required: true },
        { key: 'vehicule', label: 'J’ai un véhicule', type: 'checkbox' },
        { key: 'disponible', label: 'Je suis disponible', type: 'checkbox' },
      ],
      value: me ?? { disponible: true },
      save: (value) =>
        me
          ? this.service.volunteers.update(me.idVolunteer, value)
          : this.service.volunteers.add(value),
    });
  }

  protected withdraw(): void {
    const me = this.volunteer();
    if (me) this.service.volunteers.remove(me.idVolunteer);
    this.withdrawing.set(false);
  }

  protected accept(idMission: number): void {
    this.service.missions.update(idMission, { statut: StatutMission.ACCEPTEE });
  }

  protected finish(idMission: number): void {
    this.service.missions.update(idMission, { statut: StatutMission.TERMINEE });
  }
}
