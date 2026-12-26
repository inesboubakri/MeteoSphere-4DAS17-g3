import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AirZone, SyntheseZone } from '../../models/air.models';
import { AirService } from '../../services/air.service';
import { AirAnalyses } from './air-analyses';

const zone = (id: number, nom: string, type: string) => ({ id, nom, type, latitude: 36, longitude: 10 }) as unknown as AirZone;
const mesure = (zoneId: number, pollutantId: number, symbole: string, moyenne: number, seuilAlerte: number, indice: string) =>
  ({ zoneId, pollutantId, symbole, moyenne, maximum: moyenne, seuilAlerte, unite: 'µg/m3', nombreReleves: 1, indice }) as SyntheseZone;

describe('AirAnalyses', () => {
  let fixture: ComponentFixture<AirAnalyses>;
  let http: HttpTestingController;
  let page: HTMLElement;

  const repondre = (body: SyntheseZone[] | null) => {
    const request = http.expectOne((r) => r.url.endsWith('/air-readings/synthese'));
    if (body) request.flush(body);
    else request.flush(null, { status: 503, statusText: 'Indisponible' });
    fixture.detectChanges();
  };
  const noms = () => [...page.querySelectorAll('ol .name')].map((e) => e.textContent!.trim());
  const bouton = (texte: string) => [...page.querySelectorAll('button')].find((b) => b.textContent!.includes(texte))!;

  beforeEach(async () => {
    localStorage.setItem('air-analyses-boites', '["classement"]');
    await TestBed.configureTestingModule({
      imports: [AirAnalyses],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    TestBed.inject(AirService).zones.set([zone(1, 'Gabès', 'INDUSTRIEL'), zone(2, 'Tunis', 'URBAIN')]);
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(AirAnalyses);
    page = fixture.nativeElement;
    fixture.detectChanges();
  });
  afterEach(() => localStorage.removeItem('air-analyses-boites'));

  it('classe les zones selon leur pire polluant, en % du seuil', () => {
    // 60 µg/m3 de PM2.5 (120 % du seuil) est pire que 200 µg/m3 de CO (2 %).
    repondre([mesure(1, 1, 'CO', 200, 10000, 'BON'), mesure(1, 2, 'PM2.5', 60, 50, 'MAUVAIS'), mesure(2, 2, 'PM2.5', 25, 50, 'BON')]);
    expect(noms()).toEqual(['Gabès PM2.5', 'Tunis PM2.5']);
    expect(page.querySelector('ol .value')!.textContent).toBe('120 %');
  });

  it('filtre par niveau et par nom sans tenir compte des accents', () => {
    repondre([mesure(1, 2, 'PM2.5', 60, 50, 'MAUVAIS'), mesure(2, 2, 'PM2.5', 25, 50, 'BON')]);
    bouton('Bon').click();
    fixture.detectChanges();
    expect(noms()).toEqual(['Tunis PM2.5']);
    bouton('Effacer').click();
    const recherche = page.querySelector<HTMLInputElement>('input[type=search]')!;
    recherche.value = 'gabes';
    recherche.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    expect(noms()).toEqual(['Gabès PM2.5']);
  });

  it('propose de réessayer quand le service ne répond pas', () => {
    repondre(null);
    expect(page.textContent).toContain('n’ont pas pu être chargées');
    bouton('Réessayer').click();
    fixture.detectChanges();
    repondre([mesure(2, 2, 'PM2.5', 25, 50, 'BON')]);
    expect(noms()).toEqual(['Tunis PM2.5']);
  });
});
