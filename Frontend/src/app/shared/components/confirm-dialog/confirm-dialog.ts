import { Component, input, output } from '@angular/core';
import { Modal } from '../modal/modal';

@Component({
  selector: 'app-confirm-dialog',
  imports: [Modal],
  templateUrl: './confirm-dialog.html',
  styleUrl: './confirm-dialog.css',
})
export class ConfirmDialog {
  readonly action = input('Supprimer');
  readonly message = input('Voulez-vous vraiment supprimer cet élément ?');
  readonly confirmed = output<void>();
  readonly cancelled = output<void>();
}
