import { Component, input } from '@angular/core';
import { Column, Row } from '../../models/table-config';
import { CellPipe } from '../../pipes/cell.pipe';
import { StatusBadge } from '../status-badge/status-badge';

/** Fiche « libellé : valeur » d'un élément. */
@Component({
  selector: 'app-info-card',
  imports: [CellPipe, StatusBadge],
  templateUrl: './info-card.html',
  styleUrl: './info-card.css',
})
export class InfoCard {
  readonly heading = input('');
  readonly columns = input<Column[]>([]);
  readonly item = input<Row>({});
}
