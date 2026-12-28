import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { Icon } from '../../../../shared/components/icon/icon';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { ForecastsService } from '../../services/forecasts.service';

interface Message {
  parAssistant: boolean;
  texte: string;
  parIa?: boolean;
}

/** Questions sur la météo. La conversation reste dans la page : elle n'est pas enregistrée. */
@Component({
  selector: 'app-weather-assistant',
  imports: [FormsModule, Icon, PageHeader, RouterLink],
  templateUrl: './weather-assistant.html',
  styleUrl: './weather-assistant.css',
})
export class WeatherAssistant {
  protected readonly service = inject(ForecastsService);
  private readonly auth = inject(AuthService);

  protected readonly suggestions = ['Fera-t-il beau demain ?', 'Dois-je prendre un parapluie ?', 'Y aura-t-il du vent samedi ?'];
  protected readonly messages = signal<Message[]>([]);
  protected readonly waiting = signal(false);
  protected readonly question = signal('');
  /** Ville utilisée quand la question n'en cite aucune. */
  protected readonly chosenId = signal<number | undefined>(undefined);
  protected readonly cityId = computed(
    () => this.chosenId() ?? this.service.favouriteCity(this.auth.userId()) ?? this.service.cities.all()[0]?.idCity,
  );

  protected ask(text = this.question()): void {
    const question = text.trim();
    if (question.length < 3 || this.waiting()) return;
    const historique = this.messages().slice(-6).map(({ parAssistant, texte }) => ({ parAssistant, texte }));
    this.messages.update((list) => [...list, { parAssistant: false, texte: question }]);
    this.question.set('');
    this.waiting.set(true);
    this.service.ask(question, this.cityId(), historique).subscribe({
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
