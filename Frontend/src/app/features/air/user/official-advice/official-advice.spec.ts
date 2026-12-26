import { TestBed } from '@angular/core/testing';
import { AirService } from '../../services/air.service';
import { ConseilOfficiel, StatutConseil } from '../../models/air.models';
import { OfficialAdvice } from './official-advice';

describe('OfficialAdvice', () => {
  it('groupe les conseils par raison et signale ceux à vérifier', async () => {
    await TestBed.configureTestingModule({ imports: [OfficialAdvice] }).compileComponents();
    const base = { profil: 'ASTHMATIQUE', situation: null, texteOriginal: 'x', source: 'CDC', url: 'https://www.cdc.gov', dateImport: '' };
    TestBed.inject(AirService).officiels.set([1, 2, 3, 4].map((id) => ({
      ...base, id, texte: `Conseil ${id}`, statut: id === 1 ? StatutConseil.A_VERIFIER : StatutConseil.VERIFIE,
    })) as ConseilOfficiel[]);
    const fixture = TestBed.createComponent(OfficialAdvice);
    fixture.detectChanges();
    const page: HTMLElement = fixture.nativeElement;
    expect(page.querySelector('h4')?.textContent).toBe('Asthmatique');
    expect(page.querySelectorAll('li').length).toBe(3);
    expect(page.textContent).toContain('traduction automatique');
    page.querySelector('button')!.click();
    fixture.detectChanges();
    expect(page.querySelectorAll('li').length).toBe(4);
  });
});
