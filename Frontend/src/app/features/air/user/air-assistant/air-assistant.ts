import { Component, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Icon } from '../../../../shared/components/icon/icon';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { fieldError } from '../../../../shared/models/field-rules';
import { AirService } from '../../services/air.service';

interface Message {
  parAssistant: boolean;
  texte: string;
  parIa?: boolean;
}

/** Questions sur l'air. La conversation reste dans la page : elle n'est pas enregistrée. */
@Component({
  selector: 'app-air-assistant',
  imports: [FormsModule, Icon, PageHeader, RouterLink],
  templateUrl: './air-assistant.html',
  styleUrl: './air-assistant.css',
})
export class AirAssistant {
  protected readonly service = inject(AirService);
  /** ?zone=… quand on vient de la fiche d'une zone. */
  readonly zone = input<string>();

  protected readonly suggestions = ['Puis-je faire du sport dehors aujourd’hui ?', 'Que signifie PM2.5 ?', 'Où l’air est-il le meilleur en ce moment ?'];
  protected readonly messages = signal<Message[]>([]);
  protected readonly waiting = signal(false);
  protected readonly question = signal('');
  protected readonly erreur = computed(() => (this.question().trim() ? fieldError({ key: 'question', label: 'Question', type: 'text', minLength: 3, maxLength: 500 }, this.question()) : ''));

  private readonly chosenId = signal<number | undefined>(undefined);
  protected readonly current = computed(() => {
    const zones = this.service.zones.all();
    const id = this.chosenId() ?? Number(this.zone());
    return zones.find((z) => z.id === id) ?? zones.find((z) => z.nom === 'Tunis') ?? zones[0];
  });

  protected choose(id: string): void {
    this.chosenId.set(Number(id));
    // Les réponses précédentes parlaient d'une autre zone.
    this.messages.set([]);
  }

  protected ask(text = this.question()): void {
    const question = text.trim();
    const zone = this.current();
    if (question.length < 3 || question.length > 500 || !zone || this.waiting()) return;
    const historique = this.messages().slice(-6).map(({ parAssistant, texte }) => ({ parAssistant, texte }));
    this.messages.update((list) => [...list, { parAssistant: false, texte: question }]);
    this.question.set('');
    this.waiting.set(true);
    this.service.demander(question, zone.id, historique).subscribe({
      next: ({ texte, parIa }) => {
        this.messages.update((list) => [...list, { parAssistant: true, texte: texte.replaceAll('**', ''), parIa }]);
        this.waiting.set(false);
      },
      error: () => {
        // Question remise dans le champ pour pouvoir réessayer.
        this.messages.update((list) => list.slice(0, -1));
        this.question.set(question);
        this.waiting.set(false);
      },
    });
  }
}
