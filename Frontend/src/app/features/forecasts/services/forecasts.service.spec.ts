import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { TypePrevision } from '../models/forecast.models';
import { ForecastsService } from './forecasts.service';

const forecast = (idForecast: number, dateCible: string) => ({
  idForecast, dateEmission: '2020-01-01T06:00:00', dateCible, datePrevision: dateCible, typePrevision: 'HORAIRE',
  temperature: 20, temperatureCorrigee: 22.5, city: { idCity: 1 }, forecastModel: { idModel: 2 }, weatherCondition: null,
});

describe('ForecastsService', () => {
  let service: ForecastsService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(ForecastsService);
    http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/forecasts').flush([forecast(2, '2999-01-01T15:00:00'), forecast(1, '2999-01-01T12:00:00'), forecast(3, '2020-01-01T12:00:00')]);
  });

  it('affiche les prévisions à venir, triées, avec la température corrigée', () => {
    const list = service.forecastsOf(1, TypePrevision.HORAIRE);
    expect(list.map((f) => f.idForecast)).toEqual([1, 2]);
    expect(list[0].temperature).toBe(22.5);
    expect(service.forecasts.find(1)?.temperature).toBe(20);
  });

  it('envoie les objets liés au backend puis recharge', () => {
    service.forecasts.update(1, { temperature: 25 });
    const put = http.expectOne({ method: 'PUT', url: '/api/forecasts/1' });
    expect(put.request.body).toMatchObject({ temperature: 25, city: { idCity: 1 }, forecastModel: { idModel: 2 }, weatherCondition: null });
    put.flush({});
    http.expectOne('/api/forecasts');
  });

  it('montre le message d’erreur du backend', () => {
    service.recalculate(1, 2);
    http.expectOne('/api/forecast-accuracies/recalculate?cityId=1&modelId=2')
      .flush({ message: 'Service distant indisponible' }, { status: 503, statusText: 'Service Unavailable' });
    expect(service.error()).toBe('Service distant indisponible');
  });
});
