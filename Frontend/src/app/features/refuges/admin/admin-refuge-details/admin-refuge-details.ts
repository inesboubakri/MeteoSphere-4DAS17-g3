import { Component, inject } from '@angular/core';
import { AdminDetails } from '../../../../shared/components/admin-details/admin-details';
import { RefugesService } from '../../services/refuges.service';
import { refugesTables } from '../refuges.tables';

@Component({
  selector: 'app-admin-refuge-details',
  imports: [AdminDetails],
  templateUrl: './admin-refuge-details.html',
  styleUrl: './admin-refuge-details.css',
})
export class AdminRefugeDetails {
  protected readonly tables = refugesTables(inject(RefugesService));
}
