import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { vi } from 'vitest';
import { OrigineZone, PollutionSource, TypeSourcePollution, TypeZone } from '../../models/air.models';
import { AirService } from '../../services/air.service';
import { AdminZoneForm } from './admin-zone-form';

describe('AdminZoneForm', () => {
  const trouvee = (osmId: string, nom: string) => ({
    osmId, nom, type: TypeSourcePollution.USINE, latitude: 36.41, longitude: 10.61, distanceKm: 1, pollutantIds: [1], masquee: false,
  });

  async function create() {
    const service = TestBed.inject(AirService);
    vi.spyOn(service, 'chercherLieux').mockReturnValue(of([{ nom: 'Hammamet', region: 'Nabeul', pays: 'Tunisie', latitude: 36.4, longitude: 10.6 }]));
    vi.spyOn(service, 'sourcesProches').mockReturnValue(of([trouvee('way/1', 'Cimenterie'), trouvee('way/2', 'Briqueterie')]));
    vi.spyOn(service, 'verifierZone').mockReturnValue(of({ erreurs: {}, lieu: 'Hammamet' }));
    vi.spyOn(service, 'reload').mockReturnValue(undefined);
    const fixture = TestBed.createComponent(AdminZoneForm);
    fixture.detectChanges();
    await vi.advanceTimersByTimeAsync(0); // ngModel se prépare après le premier affichage
    const element = fixture.nativeElement as HTMLElement;
    const type = (value: string) => {
      const input = element.querySelector<HTMLInputElement>('#z-nom')!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
      fixture.detectChanges();
    };
    const click = (text: string, index = 0) => {
      [...element.querySelectorAll('button')].filter((b) => b.textContent!.includes(text))[index].click();
      fixture.detectChanges();
    };
    const errors = () => [...element.querySelectorAll('.error')].map((e) => e.textContent!.trim());
    return { service, fixture, element, type, click, errors };
  }

  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  it('refuse « ssss » pendant la frappe', async () => {
    const { type, errors } = await create();
    expect(errors()).toEqual([]);
    type('ssss');
    expect(errors()).toEqual(['Ce texte ne ressemble pas à un vrai nom.']);
  });

  it('montre le refus du backend sous le nom', async () => {
    const { service, fixture, type, click, errors } = await create();
    type('Hamma');
    vi.advanceTimersByTime(400);
    fixture.detectChanges();
    click('📍 Hammamet');
    vi.mocked(service.verifierZone).mockReturnValue(of({ erreurs: { nom: 'Aucun lieu « asdf » ici.' }, lieu: 'Hammamet' }));
    type('asdf');
    vi.advanceTimersByTime(600);
    fixture.detectChanges();
    expect(errors()).toContain('Aucun lieu « asdf » ici.');
  });

  it('enregistre seulement les sources décidées, sans recréer la zone après un échec', async () => {
    const { service, fixture, type, click, errors } = await create();
    type('Hamma');
    vi.advanceTimersByTime(400);
    fixture.detectChanges();
    click('📍 Hammamet');
    click('Confirmer');
    click('Supprimer', 1);
    const zone = { id: 7, nom: 'Hammamet', latitude: 36.4, longitude: 10.6, type: TypeZone.RESIDENTIEL, origine: OrigineZone.ADMIN };
    const enregistrerZone = vi.spyOn(service, 'enregistrerZone').mockReturnValue(of(zone));
    const masquer = vi.spyOn(service, 'masquerSource').mockReturnValue(of(null));
    const source = vi.spyOn(service, 'enregistrerSource').mockReturnValueOnce(throwError(() => ({ status: 400, error: { nom: 'Refusée' } })))
      .mockReturnValue(of({ id: 9 } as PollutionSource));
    let fini = false;
    fixture.componentInstance.finished.subscribe(() => (fini = true));

    click('Enregistrer');
    expect(errors()[0]).toContain('pas la source « Cimenterie »');
    expect(fini).toBe(false);

    click('Enregistrer');
    expect(fini).toBe(true);
    expect(enregistrerZone.mock.calls.map(([id]) => id)).toEqual([undefined, 7]);
    expect(source.mock.calls[1][1]).toMatchObject({ nom: 'Cimenterie', zoneId: 7 });
    expect(masquer.mock.calls).toEqual([['way/2', true]]);
  });

  it('montre les sources déjà enregistrées et supprime celle qu’on retire', async () => {
    const { service, fixture, element, click } = await create();
    const zone = { id: 7, nom: 'Hammamet', latitude: 36.4, longitude: 10.6, type: TypeZone.RESIDENTIEL, origine: OrigineZone.ADMIN };
    service.sources.set([{ ...trouvee('', 'Cimenterie'), id: 3, zoneId: 7, typeEmission: 'Poussières' }]);
    fixture.componentRef.setInput('zone', zone);
    fixture.detectChanges();
    const etats = () => [...element.querySelectorAll('.state')].map((e) => e.textContent);
    expect(etats()).toEqual(['Enregistrée', 'À confirmer']); // la cimenterie de la carte n'est pas proposée deux fois

    click('Supprimer');
    vi.spyOn(service, 'enregistrerZone').mockReturnValue(of(zone));
    const supprimer = vi.spyOn(service, 'supprimerSource').mockReturnValue(of(null));
    click('Enregistrer');
    expect(supprimer).toHaveBeenCalledWith(3);
  });
});
