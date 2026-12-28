import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, of, switchMap, tap } from 'rxjs';
import { Icon } from '../../../../shared/components/icon/icon';
import { LineChart } from '../../../../shared/components/line-chart/line-chart';
import { MapMarker, MapView } from '../../../../shared/components/map/map';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { enumOptions } from '../../../../shared/models/table-config';
import { AirReading, AirZone, COULEURS_INDICE, IndiceQualiteAir, SourceAffichee, SyntheseZone, TypeZone, sourceMarker } from '../../models/air.models';
import { AirService } from '../../services/air.service';
import { SourceList } from '../source-list/source-list';

interface Ligne {
  zone: AirZone;
  mesure: SyntheseZone;
  /** Moyenne en pourcentage du seuil d'alerte : compare des polluants aux unités différentes. */
  part: number;
}

const BOITES = [
  { cle: 'carte', label: 'Carte' },
  { cle: 'classement', label: 'Classement' },
  { cle: 'evolution', label: 'Évolution' },
  { cle: 'sources', label: 'Sources' },
  { cle: 'tableau', label: 'Tableau' },
];
const CLE_BOITES = 'air-analyses-boites';
const LIGNES_VISIBLES = 8;

const sansAccents = (text: string) => text.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase();

/** Une seule page : des filtres communs, puis les boîtes que l'utilisateur choisit d'afficher. */
@Component({
  selector: 'app-air-analyses',
  imports: [DatePipe, DecimalPipe, Icon, LineChart, MapView, PageHeader, RouterLink, SourceList, StatusBadge],
  templateUrl: './air-analyses.html',
  styleUrl: './air-analyses.css',
})
export class AirAnalyses {
  protected readonly service = inject(AirService);

  protected readonly periodes = [{ jours: 1, label: '24 heures' }, { jours: 7, label: '7 jours' }, { jours: 30, label: '30 jours' }];
  protected readonly types = enumOptions(TypeZone);
  protected readonly boites = BOITES;
  protected readonly couleurs = COULEURS_INDICE;

  // ---- Filtres communs à toutes les boîtes
  protected readonly jours = signal(1);
  /** 0 : le pire polluant de chaque zone. */
  protected readonly pollutantId = signal(0);
  protected readonly type = signal('');
  protected readonly nom = signal('');
  protected readonly niveau = signal<IndiceQualiteAir | undefined>(undefined);
  protected readonly filtre = computed(() => this.jours() !== 1 || !!this.pollutantId() || !!this.type() || !!this.nom() || !!this.niveau());

  protected readonly visibles = signal<string[]>(this.lireBoites());
  protected readonly toutVoir = signal(false);
  private readonly choix = signal<number | undefined>(undefined);

  protected readonly chargement = signal(true);
  protected readonly echec = signal(false);
  private readonly essai = signal(0);
  private readonly synthese = toSignal(
    toObservable(computed(() => ({ jours: this.jours(), essai: this.essai() }))).pipe(
      tap(() => {
        this.chargement.set(true);
        this.echec.set(false);
      }),
      switchMap(({ jours }) => this.service.synthese(jours).pipe(
        catchError(() => {
          this.echec.set(true);
          return of<SyntheseZone[]>([]);
        }),
      )),
      tap(() => this.chargement.set(false)),
    ),
    { initialValue: [] },
  );

  /** Une ligne par zone, la plus polluée d'abord, avant le filtre par niveau. */
  private readonly lignes = computed<Ligne[]>(() => {
    const nom = sansAccents(this.nom().trim());
    const parZone = new Map<number, Ligne>();
    for (const mesure of this.synthese()) {
      if (this.pollutantId() && mesure.pollutantId !== this.pollutantId()) continue;
      const zone = this.service.zones.find(mesure.zoneId);
      if (!zone || (this.type() && zone.type !== this.type()) || !sansAccents(zone.nom).includes(nom)) continue;
      const part = (100 * mesure.moyenne) / mesure.seuilAlerte;
      if (part > (parZone.get(zone.id)?.part ?? -1)) parZone.set(zone.id, { zone, mesure, part });
    }
    return [...parZone.values()].sort((a, b) => b.part - a.part);
  });
  protected readonly niveaux = computed(() =>
    enumOptions(IndiceQualiteAir).map(({ value, label }) => ({
      value: value as IndiceQualiteAir, label, nombre: this.lignes().filter((l) => l.mesure.indice === value).length,
    })),
  );
  protected readonly resultats = computed(() => this.lignes().filter((l) => !this.niveau() || l.mesure.indice === this.niveau()));
  protected readonly classement = computed(() => (this.toutVoir() ? this.resultats() : this.resultats().slice(0, LIGNES_VISIBLES)));
  /** Les barres vont jusqu'au seuil, ou plus loin s'il est dépassé. */
  protected readonly echelle = computed(() => Math.max(100, this.resultats()[0]?.part ?? 0));

  /** Zone choisie, sinon la plus polluée. */
  protected readonly selection = computed(() => this.resultats().find((l) => l.zone.id === this.choix()) ?? this.resultats()[0]);

  protected readonly serie = toSignal(
    toObservable(computed(() => {
      const ligne = this.selection();
      return ligne ? `${ligne.zone.id}/${ligne.mesure.pollutantId}/${this.jours()}` : '';
    })).pipe(
      switchMap((cle) => {
        if (!cle) return of<AirReading[]>([]);
        const [zone, polluant, jours] = cle.split('/').map(Number);
        return this.service.relevesParPeriode(zone, polluant, isoLocal(Date.now() - jours * 86_400_000), isoLocal(Date.now()))
          .pipe(catchError(() => of<AirReading[]>([])));
      }),
    ),
    { initialValue: [] },
  );
  protected readonly points = computed(() => this.serie().map((r) => ({ date: r.dateMesure, value: r.concentration })));

  protected readonly sources = computed<SourceAffichee[]>(() => {
    const zones = new Map(this.resultats().map((l) => [l.zone.id, l.zone.nom]));
    return this.service.sources.all()
      .filter((s) => s.zoneId !== null && zones.has(s.zoneId) && (!this.pollutantId() || s.pollutantIds.includes(this.pollutantId())))
      .map((s) => ({ ...s, cle: `c${s.id}`, confirmee: true, lieu: zones.get(s.zoneId!)! }));
  });

  protected readonly markers = computed<MapMarker[]>(() => {
    const choisie = this.selection();
    return [
      ...(this.visibles().includes('sources') ? this.sources().map(sourceMarker) : []),
      // La zone choisie en dernier, pour rester au-dessus des autres.
      ...this.resultats().filter((l) => l !== choisie).concat(choisie ?? []).map((l) => ({
        id: l.zone.id, latitude: l.zone.latitude, longitude: l.zone.longitude,
        color: l.mesure.indice ? COULEURS_INDICE[l.mesure.indice] : 'var(--text-soft)',
        label: `${l.zone.nom} : ${Math.round(l.part)} % du seuil (${l.mesure.symbole})`,
        ...(l === choisie ? { text: l.zone.nom, color: 'var(--navy)' } : {}),
      })),
    ];
  });

  constructor() {
    effect(() => {
      try {
        localStorage.setItem(CLE_BOITES, JSON.stringify(this.visibles()));
      } catch { /* stockage bloqué : le choix n'est pas retenu */ }
    });
  }

  private lireBoites(): string[] {
    try {
      const lues: unknown = JSON.parse(localStorage.getItem(CLE_BOITES) ?? '');
      if (Array.isArray(lues)) return BOITES.map((b) => b.cle).filter((cle) => lues.includes(cle));
    } catch { /* premier passage */ }
    return ['carte', 'classement', 'evolution'];
  }

  protected basculer(cle: string): void {
    this.visibles.update((list) => (list.includes(cle) ? list.filter((c) => c !== cle) : [...list, cle]));
  }

  protected choisir(id: number | undefined): void {
    if (id) this.choix.set(id);
  }

  protected reessayer(): void {
    this.service.load();
    this.essai.update((n) => n + 1);
  }

  protected effacer(): void {
    this.jours.set(1);
    this.pollutantId.set(0);
    this.type.set('');
    this.nom.set('');
    this.niveau.set(undefined);
  }
}

/** Date locale au format attendu par le backend, sans fuseau. */
function isoLocal(time: number): string {
  return new Date(time - new Date(time).getTimezoneOffset() * 60_000).toISOString().slice(0, 19);
}
