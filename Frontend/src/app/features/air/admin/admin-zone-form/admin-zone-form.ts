import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, input, output, signal, untracked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable, Subscription, concat, concatMap, defer, last, of, tap } from 'rxjs';
import { ErrorService } from '../../../../core/http/error.service';
import { FormModal } from '../../../../shared/components/form-modal/form-modal';
import { Icon } from '../../../../shared/components/icon/icon';
import { MapMarker, MapPoint, MapView } from '../../../../shared/components/map/map';
import { fieldError } from '../../../../shared/models/field-rules';
import { FieldConfig, FormRequest, Row, enumOptions } from '../../../../shared/models/table-config';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { LATITUDE, LONGITUDE, champsSource, distanceKm, erreurNom, existe } from '../../air.rules';
import { AirZone, ICONES_SOURCE, Lieu, OrigineZone, TypeSourcePollution, TypeZone, VerificationZone } from '../../models/air.models';
import { AirService } from '../../services/air.service';

const EMISSIONS: Record<TypeSourcePollution, string> = {
  USINE: 'Rejets industriels', CENTRALE: 'Combustion', ROUTE: 'Trafic routier', PORT: 'Trafic maritime', DECHARGE: 'Déchets',
};

/** Source du formulaire : déjà enregistrée (id), trouvée sur la carte (osmId) ou ajoutée à la main. */
interface LigneSource {
  cle: string;
  id?: number;
  osmId?: string;
  nom: string;
  type: TypeSourcePollution;
  typeEmission: string;
  latitude: number;
  longitude: number;
  pollutantIds: number[];
  /** proposee : pas encore décidée ; gardee : à enregistrer ou déjà enregistrée ; supprimee : à retirer. */
  etat: 'proposee' | 'gardee' | 'supprimee';
  modifiee?: boolean;
  /** Déjà masquée dans la base. */
  masquee?: boolean;
}

type Champ = 'nom' | 'latitude' | 'longitude';

/** Ajout ou modification d'une zone : le lieu est vérifié en direct, les sources proches sont à confirmer. */
@Component({
  selector: 'app-admin-zone-form',
  imports: [FormModal, FormsModule, Icon, LabelPipe, MapView],
  templateUrl: './admin-zone-form.html',
  styleUrl: './admin-zone-form.css',
})
export class AdminZoneForm {
  private readonly service = inject(AirService);
  private readonly errorService = inject(ErrorService);
  readonly zone = input<AirZone | undefined>(undefined);
  readonly finished = output<void>();

  protected readonly types = enumOptions(TypeZone);
  protected readonly icones = ICONES_SOURCE;
  protected readonly nom = signal('');
  protected readonly type = signal<TypeZone>(TypeZone.RESIDENTIEL);
  protected readonly latitude = signal<number | null>(null);
  protected readonly longitude = signal<number | null>(null);
  protected readonly touched = signal<ReadonlySet<Champ>>(new Set());
  protected readonly suggestions = signal<Lieu[]>([]);
  /** Aucun vrai lieu ne porte le nom saisi (avant le choix d'une position). */
  private readonly inconnu = signal(false);
  private readonly verification = signal<VerificationZone | undefined>(undefined);
  protected readonly etatVerification = signal<'non' | 'en cours' | 'faite' | 'indisponible'>('non');

  protected readonly lignes = signal<LigneSource[]>([]);
  protected readonly recherche = signal<'non' | 'en cours' | 'faite' | 'erreur'>('non');
  protected readonly formulaire = signal<FormRequest | undefined>(undefined);
  protected readonly saving = signal(false);
  protected readonly erreurEnvoi = signal('');
  /** Zone modifiée, ou déjà créée quand une source a été refusée ensuite : on ne la crée pas deux fois. */
  private zoneId?: number;
  /** Le nom saisi à la main n'est pas remplacé par celui de la carte. */
  private nomAutomatique = true;
  private clic = 0;
  private compteur = 0;

  protected readonly positionValide = computed(() => !fieldError(LATITUDE, this.latitude()) && !fieldError(LONGITUDE, this.longitude()));
  protected readonly center = computed<MapPoint>(() => this.zone() ?? { latitude: 35.2, longitude: 9.8 });
  protected readonly lieu = computed(() => this.verification()?.lieu);

  /** Toutes les erreurs, montrées ou non : règles immédiates, puis réponse du backend. */
  private readonly erreurs = computed<Record<Champ, string>>(() => {
    const autres = this.service.zones.all().filter((z) => z.origine !== OrigineZone.UTILISATEUR && z.id !== this.zoneId);
    const serveur = this.verification()?.erreurs ?? {};
    return {
      nom: erreurNom(this.nom())
        || (existe(autres, this.nom()) ? 'Une zone porte déjà ce nom.' : '')
        || (serveur['nom'] ?? '')
        || (this.inconnu() && !this.positionValide() ? 'Aucun lieu connu sous ce nom. Choisissez un lieu proposé, ou cliquez d’abord sur la carte.' : ''),
      latitude: fieldError(LATITUDE, this.latitude()) || (serveur['latitude'] ?? ''),
      longitude: fieldError(LONGITUDE, this.longitude()) || (serveur['longitude'] ?? ''),
    };
  });
  protected readonly visibles = computed<Record<Champ, string>>(() => {
    const erreurs = this.erreurs();
    const montrer = (champ: Champ) => (this.touched().has(champ) ? erreurs[champ] : '');
    return { nom: montrer('nom'), latitude: montrer('latitude'), longitude: montrer('longitude') };
  });

  protected readonly markers = computed<MapMarker[]>(() => [
    ...this.lignes().filter((s) => s.etat !== 'supprimee').map((s) => ({
      latitude: s.latitude, longitude: s.longitude, label: s.nom, text: ICONES_SOURCE[s.type], color: s.etat === 'gardee' ? 'var(--orange)' : 'var(--white)',
    })),
    ...(this.positionValide()
      ? [{ latitude: this.latitude()!, longitude: this.longitude()!, label: this.nom() || 'Nouvelle zone', text: '📍', color: 'var(--navy)' }]
      : []),
  ]);

  constructor() {
    effect(() => {
      const zone = this.zone();
      // Une seule fois : un rechargement ne doit pas effacer la saisie.
      if (!zone || this.zoneId === zone.id) return;
      this.zoneId = zone.id;
      untracked(() => {
        this.nom.set(zone.nom);
        this.nomAutomatique = false;
        this.type.set(zone.type);
        this.latitude.set(zone.latitude);
        this.longitude.set(zone.longitude);
        this.lignes.set(this.service.sources.all().filter((s) => s.zoneId === zone.id)
          .map((s) => ({ ...s, cle: `c${s.id}`, etat: 'gardee' as const })));
        this.chercherSources();
      });
    });
    // Contrôle par le backend, une demi-seconde après la dernière frappe.
    effect((onCleanup) => {
      const nom = this.nom().trim();
      const latitude = this.latitude();
      const longitude = this.longitude();
      const zone = this.zone();
      untracked(() => {
        this.verification.set(undefined);
        this.etatVerification.set('non');
      });
      const inchangee = zone && zone.nom === nom && zone.latitude === latitude && zone.longitude === longitude;
      if (inchangee || erreurNom(nom) || !this.positionValide()) return;
      untracked(() => this.etatVerification.set('en cours'));
      let lecture: Subscription | undefined;
      const attente = setTimeout(() => {
        lecture = this.service.verifierZone(this.zoneId, nom, latitude!, longitude!).subscribe({
          next: (resultat) => {
            this.verification.set(resultat);
            this.etatVerification.set(resultat.lieu || Object.keys(resultat.erreurs).length ? 'faite' : 'indisponible');
          },
          error: () => this.etatVerification.set('indisponible'),
        });
      }, 500);
      onCleanup(() => {
        clearTimeout(attente);
        lecture?.unsubscribe();
      });
    });
  }

  protected toucher(champ: Champ): void {
    this.touched.update((set) => new Set(set).add(champ));
  }

  // ===================== Nom et position =====================

  private attenteLieux?: ReturnType<typeof setTimeout>;

  protected renommer(nom: string): void {
    this.nom.set(nom);
    this.toucher('nom');
    this.nomAutomatique = !nom.trim();
    this.inconnu.set(false);
    clearTimeout(this.attenteLieux);
    if (erreurNom(nom)) {
      this.suggestions.set([]);
      return;
    }
    this.attenteLieux = setTimeout(() => {
      this.service.chercherLieux(nom.trim()).subscribe({
        next: (lieux) => {
          if (this.nom() !== nom) return;
          this.suggestions.set(lieux);
          this.inconnu.set(!lieux.length);
        },
        error: () => this.suggestions.set([]),
      });
    }, 350);
  }

  protected choisir(lieu: Lieu): void {
    this.nom.set(lieu.nom);
    this.nomAutomatique = false;
    this.placer(lieu);
  }

  protected placer({ latitude, longitude }: MapPoint): void {
    this.latitude.set(latitude);
    this.longitude.set(longitude);
    this.touched.set(new Set<Champ>(['nom', 'latitude', 'longitude']));
    this.suggestions.set([]);
    const clic = ++this.clic;
    if (this.nomAutomatique) {
      this.service.point(latitude, longitude).subscribe({
        next: (point) => { if (clic === this.clic && this.nomAutomatique) this.nom.set(point.nom ?? ''); },
        error: () => undefined,
      });
    }
    this.chercherSources();
  }

  // ===================== Sources =====================

  protected chercherSources(): void {
    if (!this.positionValide()) return;
    const clic = this.clic;
    // Les sources enregistrées ou ajoutées à la main restent ; celles de la carte dépendent de la position.
    this.lignes.update((list) => list.filter((s) => s.id || !s.osmId));
    this.recherche.set('en cours');
    this.service.sourcesProches(this.latitude()!, this.longitude()!, true).subscribe({
      next: (list) => {
        if (clic !== this.clic) return;
        this.lignes.update((lignes) => [
          ...lignes,
          ...list.filter((s) => !existe(lignes, s.nom)).map((s) => ({
            ...s, cle: s.osmId, typeEmission: EMISSIONS[s.type], etat: s.masquee ? 'supprimee' as const : 'proposee' as const,
          })),
        ]);
        this.recherche.set('faite');
      },
      error: () => { if (clic === this.clic) this.recherche.set('erreur'); },
    });
  }

  protected distance(source: LigneSource): string {
    return this.positionValide()
      ? `${distanceKm(this.latitude()!, this.longitude()!, source.latitude, source.longitude).toFixed(1).replace('.', ',')} km` : '';
  }

  protected polluants(source: LigneSource): string {
    return source.pollutantIds.map((id) => this.service.pollutantName(id)).join(', ') || 'aucun polluant choisi';
  }

  protected statut(source: LigneSource): string {
    if (source.etat === 'proposee') return 'À confirmer';
    if (source.etat === 'supprimee') return 'Supprimée';
    return source.id ? (source.modifiee ? 'Modifiée' : 'Enregistrée') : source.osmId ? 'Confirmée' : 'Ajoutée';
  }

  private champs(cle?: string): FieldConfig[] {
    return champsSource(() => this.service.pollutants.all(), () => ({
      zone: { latitude: this.latitude()!, longitude: this.longitude()! },
      autres: this.lignes().filter((s) => s.cle !== cle && s.etat === 'gardee'),
    }));
  }

  protected confirmer(source: LigneSource): void {
    // Un nom de carte trop long ou en double se corrige dans le formulaire.
    const correcte = this.champs(source.cle).every((champ) => !fieldError(champ, source[champ.key as keyof LigneSource], source));
    if (correcte) this.remplacer(source.cle, { etat: 'gardee' });
    else this.modifier(source);
  }

  protected modifier(source: LigneSource): void {
    this.formulaire.set({
      title: `Modifier — ${source.nom}`, fields: this.champs(source.cle), value: source,
      save: (value) => this.remplacer(source.cle, { ...value, etat: 'gardee', modifiee: true }),
    });
  }

  protected ajouterSource(): void {
    this.formulaire.set({
      title: 'Ajouter une source', fields: this.champs(),
      value: { latitude: this.latitude(), longitude: this.longitude() },
      save: (value: Row) => this.lignes.update((list) => [
        ...list, { ...(value as LigneSource), cle: `m${++this.compteur}`, etat: 'gardee' },
      ]),
    });
  }

  protected supprimer(source: LigneSource): void {
    if (source.id || source.osmId) this.remplacer(source.cle, { etat: 'supprimee' });
    else this.lignes.update((list) => list.filter((s) => s.cle !== source.cle));
  }

  protected retablir(source: LigneSource): void {
    this.remplacer(source.cle, { etat: source.id ? 'gardee' : 'proposee' });
  }

  private remplacer(cle: string, changes: Partial<LigneSource>): void {
    this.lignes.update((list) => list.map((s) => (s.cle === cle ? { ...s, ...changes } : s)));
  }

  // ===================== Enregistrement =====================

  protected save(): void {
    this.touched.set(new Set<Champ>(['nom', 'latitude', 'longitude']));
    this.erreurEnvoi.set('');
    if (Object.values(this.erreurs()).some((message) => message) || this.saving()) return;
    this.saving.set(true);
    const zone = { nom: this.nom().trim(), type: this.type(), latitude: this.latitude(), longitude: this.longitude() };
    let etape = '';
    this.service.enregistrerZone(this.zoneId, zone).pipe(
      tap((saved) => (this.zoneId = saved.id)),
      concatMap((saved) => concat(of(null), ...this.lignes().map((source) => defer(() => {
        etape = source.nom;
        return this.enregistrerLigne(source, saved.id);
      })))),
      last(),
    ).subscribe({
      next: () => {
        this.service.reload();
        this.finished.emit();
      },
      error: (error: HttpErrorResponse) => {
        this.saving.set(false);
        const erreurs = this.errorService.fieldErrors(error);
        this.errorService.clear();
        if (etape) {
          this.service.reload();
          this.erreurEnvoi.set(`La zone est enregistrée, mais pas la source « ${etape} » : ${Object.values(erreurs).join(' ')}`);
        } else if (erreurs['']) {
          this.erreurEnvoi.set(erreurs['']);
        } else {
          this.verification.set({ erreurs, lieu: this.lieu() ?? null });
        }
      },
    });
  }

  /** Une opération par ligne changée ; la ligne est mise à jour pour ne pas être envoyée deux fois. */
  private enregistrerLigne(source: LigneSource, zoneId: number): Observable<unknown> {
    const { cle, id, osmId, nom, type, typeEmission, latitude, longitude, pollutantIds, etat, modifiee, masquee } = source;
    if (etat === 'supprimee') {
      if (id) return this.service.supprimerSource(id).pipe(tap(() => this.lignes.update((list) => list.filter((s) => s.cle !== cle))));
      return masquee ? of(null) : this.service.masquerSource(osmId!, true).pipe(tap(() => this.remplacer(cle, { masquee: true })));
    }
    const operations: Observable<unknown>[] = [of(null)];
    if (masquee) operations.push(this.service.masquerSource(osmId!, false).pipe(tap(() => this.remplacer(cle, { masquee: false }))));
    if (etat === 'gardee' && (!id || modifiee)) {
      operations.push(this.service.enregistrerSource(id, { nom, type, typeEmission, latitude, longitude, pollutantIds, zoneId })
        .pipe(tap((saved) => this.remplacer(cle, { id: saved.id, modifiee: false }))));
    }
    return concat(...operations);
  }
}
