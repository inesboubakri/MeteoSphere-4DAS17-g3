import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { WeatherAssistant } from './weather-assistant';

describe('WeatherAssistant', () => {
  it('envoie la question avec la ville affichée et montre la réponse', () => {
    TestBed.configureTestingModule({
      imports: [WeatherAssistant], providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    const fixture = TestBed.createComponent(WeatherAssistant);
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/cities').flush([{ idCity: 4, nom: 'Sfax' }]);
    fixture.detectChanges();
    fixture.nativeElement.querySelector('.talk button').click();
    const post = http.expectOne({ method: 'POST', url: '/api/weather-assistant' });
    expect(post.request.body).toEqual({ question: 'Fera-t-il beau demain ?', cityId: 4, historique: [] });
    post.flush({ texte: 'Oui, il fera beau.', parIa: false });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Oui, il fera beau.');
    expect(fixture.nativeElement.textContent).toContain('sans IA');
  });
});
