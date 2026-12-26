import { Component, computed, inject } from '@angular/core';
import { AdminForm } from '../../../../shared/components/admin-form/admin-form';
import { RefugesService } from '../../services/refuges.service';
import { refugesTables } from '../refuges.tables';

@Component({
  selector: 'app-admin-refuge-form',
  imports: [AdminForm],
  templateUrl: './admin-refuge-form.html',
  styleUrl: './admin-refuge-form.css',
})
export class AdminRefugeForm {
  private readonly service = inject(RefugesService);
  // Recalculé quand les données arrivent, sinon les listes déroulantes restent vides après un rafraîchissement.
  protected readonly tables = computed(() => refugesTables(this.service));
}
