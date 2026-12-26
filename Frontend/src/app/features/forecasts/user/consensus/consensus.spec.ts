import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ConsensusCard } from './consensus';

describe('ConsensusCard', () => {
  it('affiche la valeur, les modèles et prévient quand ils ne sont pas d’accord', () => {
    TestBed.configureTestingModule({ imports: [ConsensusCard], providers: [provideHttpClient(), provideHttpClientTesting()] });
    const fixture = TestBed.createComponent(ConsensusCard);
    fixture.componentRef.setInput('idForecast', 7);
    fixture.detectChanges();
    TestBed.inject(HttpTestingController).expectOne('/api/forecasts/7/consensus').flush({
      valeur: 14, ecart: 8, fiable: false,
      modeles: [
        { modele: 'ECMWF', temperature: 10, poids: 33.3, erreurMoyenne: null },
        { modele: 'ICON', temperature: 18, poids: 66.7, erreurMoyenne: 0.5 },
      ],
    });
    fixture.detectChanges();
    const text = fixture.nativeElement.textContent;
    expect(text).toContain('14°');
    expect(text).toContain('Prévision incertaine');
    expect(text).toContain('se trompe de 0.5°');
  });
});
