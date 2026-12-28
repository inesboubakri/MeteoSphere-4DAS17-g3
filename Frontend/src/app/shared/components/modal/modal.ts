import { Component, ElementRef, afterNextRender, input, output, viewChild } from '@angular/core';
import { Icon } from '../icon/icon';

/** Fenêtre native du navigateur : Échap, focus et fond sont gérés par <dialog>. */
@Component({
  selector: 'app-modal',
  imports: [Icon],
  templateUrl: './modal.html',
  styleUrl: './modal.css',
  host: { 'animate.leave': 'leaving' },
})
export class Modal {
  readonly heading = input('');
  readonly closed = output<void>();
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  constructor() {
    // « ?. » : le navigateur des tests ne connaît pas showModal.
    afterNextRender(() => this.dialog().nativeElement.showModal?.());
  }

  /** Clic sur le fond. Ne rien renvoyer : avec « false », Angular annule le clic et les champs ne prennent plus le curseur. */
  protected closeOutside(event: MouseEvent): void {
    if (event.target === this.dialog().nativeElement) this.closed.emit();
  }
}
