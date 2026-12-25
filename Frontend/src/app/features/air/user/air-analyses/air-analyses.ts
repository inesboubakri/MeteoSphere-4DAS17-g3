import { DatePipe, DecimalPipe, NgTemplateOutlet } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { StatusBadge } from '../../../../shared/components/status-badge/status-badge';
import { enumOptions } from '../../../../shared/models/table-config';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import {
  AirReading, AirZone, HealthAdvice, IndiceQualiteAir, PageOf, Pollutant, PollutionMoyenne, PollutionSource, ProfilSante, TopZone,
  TypeSourcePollution, TypeZone,
} from '../../models/air.models';
import { AirService } from '../../services/air.service';

const PAGE_SIZE = 5;

/** Rapports et recherches faits par le backend (Query Methods, JPQL et pagination). */
@Component({
  selector: 'app-air-analyses',
  imports: [DatePipe, DecimalPipe, FormsModule, LabelPipe, NgTemplateOutlet, PageHeader, RouterLink, StatusBadge],
  templateUrl: './air-analyses.html',
  styleUrl: './air-analyses.css',
})
export class AirAnalyses {
  protected readonly service = inject(AirService);

  protected readonly tabs = [
    { key: 'rapports', label: 'Rapports' },
    { key: 'periode', label: 'Relevés par période' },
    { key: 'indice', label: 'Relevés par indice' },
    { key: 'zones', label: 'Zones' },
    { key: 'sources', label: 'Sources et polluants' },
    { key: 'conseils', label: 'Conseils' },
  ];
  protected readonly tab = signal('rapports');

  protected readonly indices = enumOptions(IndiceQualiteAir);
  protected readonly typesZone = enumOptions(TypeZone);
  protected readonly typesSource = enumOptions(TypeSourcePollution);
  protected readonly profils = enumOptions(ProfilSante);

  // Résultats : undefined tant que la recherche n'a pas été lancée.
  protected readonly moyennes = signal<PollutionMoyenne[] | undefined>(undefined);
  protected readonly top = signal<TopZone[] | undefined>(undefined);
  protected readonly periode = signal<AirReading[] | undefined>(undefined);
  protected readonly parIndice = signal<PageOf<AirReading> | undefined>(undefined);
  protected readonly zones = signal<AirZone[] | undefined>(undefined);
  protected readonly sources = signal<PollutionSource[] | undefined>(undefined);
  protected readonly polluants = signal<Pollutant[] | undefined>(undefined);
  protected readonly conseils = signal<HealthAdvice[] | undefined>(undefined);

  // Valeurs des formulaires
  protected limite = 5;
  protected zoneId?: number;
  protected pollutantId?: number;
  protected debut = '';
  protected fin = '';
  protected indice = IndiceQualiteAir.BON;
  protected nomZone = '';
  protected typeZone = TypeZone.RESIDENTIEL;
  protected typeSource = TypeSourcePollution.USINE;
  protected polluantSource?: number;
  protected symbole = '';
  protected niveau = IndiceQualiteAir.MOYEN;
  protected profil = ProfilSante.ASTHMATIQUE;

  constructor() {
    this.show(this.service.moyennes(), this.moyennes);
    this.chercherTop();
  }

  protected chercherTop(): void {
    this.show(this.service.topZones(this.limite), this.top);
  }

  protected chercherPeriode(): void {
    if (this.zoneId && this.pollutantId && this.debut && this.fin) {
      // Un champ « date » donne le jour : on prend du début du premier à la fin du dernier.
      const { debut, fin } = this;
      this.show(this.service.relevesParPeriode(this.zoneId, this.pollutantId, `${debut}T00:00:00`, `${fin}T23:59:59`), this.periode);
    }
  }

  protected chercherIndice(page = 0): void {
    this.show(this.service.relevesParIndice(this.indice, page, PAGE_SIZE), this.parIndice);
  }

  protected chercherZonesParNom(): void {
    this.show(this.service.zonesParNom(this.nomZone.trim()), this.zones);
  }

  protected chercherZonesParType(): void {
    this.show(this.service.zonesParType(this.typeZone), this.zones);
  }

  protected chercherSourcesParType(): void {
    this.show(this.service.sourcesParType(this.typeSource), this.sources);
  }

  protected chercherSourcesParPolluant(): void {
    if (this.polluantSource) this.show(this.service.sourcesParPolluant(this.polluantSource), this.sources);
  }

  protected chercherPolluants(): void {
    this.show(this.service.polluantsParSymbole(this.symbole.trim()), this.polluants);
  }

  protected chercherConseils(): void {
    this.show(this.service.conseilsParNiveauEtProfil(this.niveau, this.profil), this.conseils);
  }

  /** En cas d'erreur, l'intercepteur affiche déjà le message en haut de la page. */
  private show<T>(request: Observable<T>, target: { set(value: T | undefined): void }): void {
    request.subscribe({ next: (value) => target.set(value), error: () => target.set(undefined) });
  }
}
