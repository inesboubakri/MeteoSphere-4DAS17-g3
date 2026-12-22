import { Component, inject } from '@angular/core';
import { AdminList } from '../../../../shared/components/admin-list/admin-list';
import { RefugesService } from '../../services/refuges.service';
import { refugesTables } from '../refuges.tables';

@Component({
  selector: 'app-admin-refuge-list',
  imports: [AdminList],
  templateUrl: './admin-refuge-list.html',
  styleUrl: './admin-refuge-list.css',
})
export class AdminRefugeList {
  protected readonly tables = refugesTables(inject(RefugesService));
}
