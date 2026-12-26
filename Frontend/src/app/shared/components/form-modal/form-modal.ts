import { Component, input, output } from '@angular/core';
import { Submission } from '../../data/submission';
import { FormRequest, Row } from '../../models/table-config';
import { EntityForm } from '../entity-form/entity-form';
import { Modal } from '../modal/modal';

/** Formulaire en fenêtre modale, utilisé par les pages à cartes. */
@Component({
  selector: 'app-form-modal',
  imports: [EntityForm, Modal],
  templateUrl: './form-modal.html',
  styleUrl: './form-modal.css',
})
export class FormModal {
  readonly request = input.required<FormRequest>();
  readonly closed = output<void>();
  protected readonly submission = new Submission();

  protected save(value: Row): void {
    this.submission.send(this.request().save(value), () => this.closed.emit());
  }
}
