import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { EntityForm } from '../../../../shared/components/entity-form/entity-form';
import { Icon } from '../../../../shared/components/icon/icon';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { Submission } from '../../../../shared/data/submission';
import { FieldConfig, Row } from '../../../../shared/models/table-config';
import { champsTache, texteFrequence } from '../../air.rules';
import { TachePlanifiee } from '../../models/air.models';
import { AirService } from '../../services/air.service';

/** Schedulers du backend : leur fréquence, leur dernier résultat, et un lancement à la main. */
@Component({
  selector: 'app-admin-air-tasks',
  imports: [DatePipe, EntityForm, Icon, PageHeader, RouterLink],
  templateUrl: './admin-air-tasks.html',
  styleUrl: './admin-air-tasks.css',
})
export class AdminAirTasks {
  private readonly service = inject(AirService);
  protected readonly submission = new Submission();
  protected readonly tasks = signal<TachePlanifiee[]>([]);
  protected readonly failed = signal(false);
  /** Tâche dont le formulaire est ouvert. */
  protected readonly edited = signal('');
  protected readonly running = signal('');
  protected fields: FieldConfig[] = [];
  protected readonly frequence = texteFrequence;

  constructor() {
    this.load();
  }

  protected load(): void {
    this.service.taches().subscribe({ next: (list) => this.tasks.set(list), error: () => this.failed.set(true) });
  }

  protected edit(task: TachePlanifiee): void {
    this.submission.reset();
    this.fields = champsTache(task.minimumMinutes);
    this.edited.set(task.nom);
  }

  protected save(task: TachePlanifiee, value: Row): void {
    this.submission.send(this.service.modifierTache(task.nom, value), () => {
      this.edited.set('');
      this.load();
    });
  }

  protected run(task: TachePlanifiee): void {
    this.running.set(task.nom);
    this.service.lancerTache(task.nom).subscribe({
      next: (result) => {
        this.running.set('');
        this.tasks.update((all) => all.map((t) => (t.nom === result.nom ? result : t)));
        this.service.load();
      },
      error: () => this.running.set(''),
    });
  }
}
