import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { AirService } from '../../services/air.service';

/** Lance à la main les schedulers qui tournent normalement la nuit (backend en profil dev). */
@Component({
  selector: 'app-admin-air-tasks',
  imports: [PageHeader, RouterLink],
  templateUrl: './admin-air-tasks.html',
  styleUrl: './admin-air-tasks.css',
})
export class AdminAirTasks {
  private readonly service = inject(AirService);

  protected readonly tasks = [
    { nom: 'depassements-seuil', titre: 'Dépassements de seuil', heure: '7 h 00', role: 'Cherche les relevés des dernières 24 heures au-dessus du seuil et écrit les alertes dans les logs.' },
    { nom: 'indices-manquants', titre: 'Indices manquants', heure: '1 h 00', role: 'Calcule l’indice des relevés qui n’en ont pas.' },
  ] as const;
  protected readonly results = signal<Record<string, string>>({});

  protected run(nom: (typeof this.tasks)[number]['nom']): void {
    this.service.lancerScheduler(nom).subscribe({
      next: (text) => {
        this.results.update((all) => ({ ...all, [nom]: text }));
        this.service.load();
      },
      error: () => this.results.update((all) => ({ ...all, [nom]: 'La tâche n’a pas pu être lancée.' })),
    });
  }
}
