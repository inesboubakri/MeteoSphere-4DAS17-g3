import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, output, signal, untracked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Icon } from '../../../../shared/components/icon/icon';
import { MapPoint } from '../../../../shared/components/map/map';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { erreurNom, existe } from '../../air.rules';
import { OrigineZone, PointAir, SourceAffichee, SourceProche } from '../../models/air.models';
import { AirService } from '../../services/air.service';
import { AirScale } from '../air-scale/air-scale';
import { SourceList } from '../source-list/source-list';
import { DailyAdvice } from '../daily-advice/daily-advice';

/** Détails d'un endroit cliqué sur la carte ; rien n'est enregistré avant « Ajouter à mes zones ». */
@Component({
  selector: 'app-point-panel',
  imports: [AirScale, DailyAdvice, DatePipe, FormsModule, Icon, SourceList, StatusBadge],
  templateUrl: './point-panel.html',
  styleUrl: './point-panel.css',
})
export class PointPanel {
  protected readonly service = inject(AirService);
  private readonly router = inject(Router);

  readonly point = input<MapPoint | undefined>(undefined);
  readonly closed = output<void>();
  /** Sources à dessiner sur la carte. */
  readonly sourcesFound = output<SourceAffichee[]>();

  protected readonly details = signal<PointAir | undefined>(undefined);
  protected readonly erreur = signal(false);
  private readonly trouvees = signal<SourceProche[] | undefined>(undefined);
  protected readonly etatRecherche = signal<'en cours' | 'erreur' | 'faite'>('en cours');
  protected readonly sources = computed(() => {
    const point = this.point();
    return point ? this.service.sourcesAutour(point.latitude, point.longitude, this.trouvees() ?? []) : [];
  });
  protected readonly ajoutEnCours = signal(false);
  protected readonly nom = signal('');
  protected readonly nomTouche = signal(false);
  protected readonly erreurNom = computed(() => erreurNom(this.nom())
    || (existe(this.service.zones.all().filter((z) => z.origine === OrigineZone.UTILISATEUR), this.nom()) ? 'Une de vos zones porte déjà ce nom.' : ''));

  constructor() {
    effect(() => this.sourcesFound.emit(this.sources()));
    effect((onCleanup) => {
      const point = this.point();
      if (!point) return;
      untracked(() => {
        this.details.set(undefined);
        this.erreur.set(false);
        this.trouvees.set(undefined);
        this.etatRecherche.set('en cours');
      });
      const { latitude, longitude } = point;
      const lecture = this.service.point(latitude, longitude).subscribe({
        next: (details) => {
          this.nom.set(details.nom ?? `Point ${latitude}, ${longitude}`);
          this.details.set(details);
        },
        error: () => this.erreur.set(true),
      });
      const recherche = this.service.sourcesProches(latitude, longitude).subscribe({
        next: (list) => {
          this.trouvees.set(list);
          this.etatRecherche.set('faite');
        },
        error: () => this.etatRecherche.set('erreur'),
      });
      // Un nouveau clic annule la recherche précédente.
      onCleanup(() => {
        lecture.unsubscribe();
        recherche.unsubscribe();
      });
    });
  }

  protected ajouter(): void {
    const point = this.point();
    this.nomTouche.set(true);
    if (!point || this.erreurNom()) return;
    this.ajoutEnCours.set(true);
    this.service.ajouterAMesZones(this.nom().trim(), point.latitude, point.longitude).subscribe({
      next: (zone) => this.router.navigate(['/app/air', zone.id]),
      error: () => this.ajoutEnCours.set(false),
    });
  }
}
