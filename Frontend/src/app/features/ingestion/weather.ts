import { Row } from '../../shared/models/table-config';

/** Météo lue dans la réponse brute d'Open-Meteo (champ « current ») ou d'OpenWeather (champ « main »). */
export interface Weather {
  temperature: number | null;
  feelsLike: number | null;
  humidity: number | null;
  windSpeed: number | null;
  precipitation: number | null;
  pressure: number | null;
  visibility: number | null;
  windDirection: number | null;
  description: string;
  weatherIcon: string;
  source: string;
}

function parse(payload: string): Row {
  try {
    return JSON.parse(payload) ?? {};
  } catch {
    return {};
  }
}

const number = (value: unknown): number | null => (typeof value === 'number' ? value : null);

export function weatherOf(payload: string): Weather {
  const data = parse(payload);
  const current: Row | undefined = data['current'];
  if (current) {
    const [description, weatherIcon] = condition(current['weather_code']);
    return {
      temperature: number(current['temperature_2m']), feelsLike: number(current['apparent_temperature']),
      humidity: number(current['relative_humidity_2m']), windSpeed: number(current['wind_speed_10m']),
      precipitation: number(current['precipitation']), pressure: number(current['pressure_msl']),
      visibility: number(current['visibility']), windDirection: number(current['wind_direction_10m']),
      description, weatherIcon, source: 'Open-Meteo',
    };
  }
  const main: Row = data['main'] ?? {};
  const wind = number(data['wind']?.['speed']);
  const [description, weatherIcon] = openWeatherCondition(data['weather']?.[0]?.['id']);
  return {
    temperature: number(main['temp']), feelsLike: number(main['feels_like']), humidity: number(main['humidity']),
    windSpeed: wind === null ? null : wind * 3.6, // OpenWeather répond en m/s
    precipitation: number(data['rain']?.['1h'] ?? data['snow']?.['1h']), pressure: number(main['pressure']),
    visibility: number(data['visibility']), windDirection: number(data['wind']?.['deg']),
    description, weatherIcon, source: 'OpenWeather',
  };
}

/** Réponse brute avec les valeurs corrigées par l'admin. Le reste ne change pas. */
export function correctPayload(payload: string, value: Row): string {
  const data = parse(payload);
  const set = (target: string, key: string, corrected: unknown, factor = 1) => {
    if (typeof corrected === 'number') data[target] = { ...data[target], [key]: corrected * factor };
  };
  if (data['current']) {
    set('current', 'temperature_2m', value['temperature']);
    set('current', 'relative_humidity_2m', value['humidity']);
    set('current', 'wind_speed_10m', value['windSpeed']);
    set('current', 'precipitation', value['precipitation']);
  } else {
    set('main', 'temp', value['temperature']);
    set('main', 'humidity', value['humidity']);
    set('wind', 'speed', value['windSpeed'], 1 / 3.6);
    set('rain', '1h', value['precipitation']);
  }
  return JSON.stringify(data);
}

/** Codes météo WMO d'Open-Meteo. */
function condition(code: unknown): [string, string] {
  if (typeof code !== 'number') return ['Conditions météo', '🌡️'];
  if (code === 0) return ['Ciel dégagé', '☀️'];
  if (code === 1) return ['Principalement dégagé', '🌤️'];
  if (code === 2) return ['Partiellement nuageux', '⛅'];
  if (code === 3) return ['Couvert', '☁️'];
  if (code <= 48) return ['Brouillard', '🌫️'];
  if (code <= 67) return ['Pluie', '🌧️'];
  if (code <= 77) return ['Neige', '❄️'];
  if (code <= 82) return ['Averses', '🌧️'];
  if (code <= 86) return ['Averses de neige', '❄️'];
  return ['Orage', '⛈️'];
}

/** OpenWeather a ses propres codes : on garde la même description que pour Open-Meteo. */
function openWeatherCondition(id: unknown): [string, string] {
  if (typeof id !== 'number') return condition(null);
  if (id < 300) return condition(95);
  if (id < 600) return condition(61);
  if (id < 700) return condition(71);
  if (id < 800) return condition(45);
  return condition(id === 800 ? 0 : id < 804 ? 2 : 3);
}
