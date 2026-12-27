import { correctPayload, weatherOf } from './weather';

describe('weather', () => {
  it('lit Open-Meteo et OpenWeather, dont le vent est en m/s', () => {
    expect(weatherOf('{"current":{"temperature_2m":0,"wind_speed_10m":20,"weather_code":3}}'))
      .toMatchObject({ temperature: 0, windSpeed: 20, humidity: null, description: 'Couvert', source: 'Open-Meteo' });
    expect(weatherOf('{"main":{"temp":12},"wind":{"speed":10},"weather":[{"id":500}]}'))
      .toMatchObject({ temperature: 12, windSpeed: 36, description: 'Pluie', source: 'OpenWeather' });
    expect(weatherOf('illisible').temperature).toBeNull();
  });

  it('corrige une valeur sans perdre les autres', () => {
    const corrected = correctPayload('{"latitude":36,"current":{"temperature_2m":10,"weather_code":3}}', { temperature: 12, humidity: null });
    expect(JSON.parse(corrected)).toEqual({ latitude: 36, current: { temperature_2m: 12, weather_code: 3 } });
  });
});
