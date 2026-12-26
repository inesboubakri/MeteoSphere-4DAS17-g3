import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { AdminForm } from '../../../../shared/components/admin-form/admin-form';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { AirService } from '../../services/air.service';
import { AdminZoneForm } from '../admin-zone-form/admin-zone-form';
import { airTables } from '../air.tables';

/** Une zone se choisit sur la carte ; les autres éléments utilisent le formulaire commun. */
@Component({
  selector: 'app-admin-air-form',
  imports: [AdminForm, AdminZoneForm, PageHeader],
  templateUrl: './admin-air-form.html',
  styleUrl: './admin-air-form.css',
})
export class AdminAirForm {
  private readonly service = inject(AirService);
  private readonly router = inject(Router);
  private readonly params = toSignal(inject(ActivatedRoute).paramMap);
  protected readonly tables = airTables(this.service);
  protected readonly isZone = computed(() => this.params()?.get('entity') === 'zones');
  protected readonly id = computed(() => this.params()?.get('id'));
  protected readonly zone = computed(() => this.service.zones.find(this.id()));

  /** Sans les sources enregistrées, le formulaire les croirait nouvelles. */
  protected readonly ready = computed(() => this.service.zones.loaded() && this.service.sources.loaded());

  protected back(): void {
    this.router.navigateByUrl('/admin/air');
  }
}
