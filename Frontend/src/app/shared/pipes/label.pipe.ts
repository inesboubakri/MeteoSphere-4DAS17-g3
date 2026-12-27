import { Pipe, PipeTransform } from '@angular/core';
import { toLabel } from '../models/table-config';

@Pipe({ name: 'label' })
export class LabelPipe implements PipeTransform {
  transform(value: unknown): string {
    return toLabel(value);
  }
}
