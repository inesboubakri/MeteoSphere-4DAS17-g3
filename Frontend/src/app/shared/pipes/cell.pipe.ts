import { formatDate } from '@angular/common';
import { Pipe, PipeTransform } from '@angular/core';
import { Column, Row } from '../models/table-config';

/** Texte affiché dans une case de tableau ou une fiche. */
@Pipe({ name: 'cell' })
export class CellPipe implements PipeTransform {
  transform(row: Row, column: Column): string {
    const value = column.value ? column.value(row) : row[column.key];
    if (value === null || value === undefined || value === '') {
      return '—';
    }
    switch (column.type) {
      case 'date':
        return formatDate(value as string, 'dd/MM/yyyy', 'en-US');
      case 'datetime':
        return formatDate(value as string, 'dd/MM/yyyy HH:mm', 'en-US');
      case 'bool':
        return value ? 'Oui' : 'Non';
      default:
        return String(value);
    }
  }
}
