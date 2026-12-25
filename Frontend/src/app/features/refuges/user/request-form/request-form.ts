import { Component, computed, inject, input } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { EntityForm } from '../../../../shared/components/entity-form/entity-form';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { Row } from '../../../../shared/models/table-config';
import { StatutAide } from '../../models/refuge.models';
import { REQUEST_FIELDS } from '../../refuges.fields';
import { RefugesService } from '../../services/refuges.service';

@Component({
  selector: 'app-request-form',
  imports: [EntityForm, PageHeader],
  templateUrl: './request-form.html',
  styleUrl: './request-form.css',
})
export class RequestForm {
  private readonly service = inject(RefugesService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  readonly id = input<string>();
  protected readonly fields = REQUEST_FIELDS;

  protected readonly request = computed(() => {
    const request = this.service.requests.find(this.id());
    return request?.userId === this.auth.userId() ? request : undefined;
  });

  protected save(value: Row): void {
    const current = this.request();
    if (current) {
      this.service.requests.update(current.idRequest, value);
    } else {
      this.service.requests.add({
        ...value, userId: this.auth.userId(), idShelter: null, statut: StatutAide.EN_ATTENTE,
        dateCreation: new Date().toISOString().slice(0, 16),
      });
    }
    this.back();
  }

  protected back(): void {
    this.router.navigateByUrl('/app/refuges');
  }
}
