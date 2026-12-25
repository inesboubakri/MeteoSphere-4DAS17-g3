import { Component, inject } from '@angular/core';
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
  protected readonly tables = refugesTables(inject(RefugesService));
}
