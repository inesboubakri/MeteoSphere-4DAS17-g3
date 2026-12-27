
import { Row, TableConfig } from '../../../shared/models/table-config';
import { IngestionService } from '../services/ingestion.service';

/** Extraction sécurisée des données météo depuis le JSON brut. */
function parsePayload(payload: unknown): Record<string, any> {
  try {
    if (typeof payload === 'object' && payload !== null) {
      return payload as Record<string, any>;
    }

    return JSON.parse(String(payload || '{}'));
  } catch {
    return {};
  }
}

/** Conversion sécurisée en nombre. */
function toNumber(value: unknown): number | null {
  if (value === null || value === undefined || value === '') {
    return null;
  }

  const number = Number(value);
  return Number.isFinite(number) ? number : null;
}

/** Extraction de la température. */
function temperature(row: Row): number | string {
  const data = parsePayload(row['payload']);

  const value = toNumber(
    data['current']?.['temperature_2m'] ??
    data['main']?.['temp']
  );

  return value ?? '—';
}

/** Extraction de l'humidité. */
function humidity(row: Row): number | string {
  const data = parsePayload(row['payload']);

  const value = toNumber(
    data['current']?.['relative_humidity_2m'] ??
    data['main']?.['humidity']
  );

  return value ?? '—';
}

/** Extraction de la vitesse du vent en km/h. */
function windSpeed(row: Row): number | string {
  const data = parsePayload(row['payload']);

  let value = toNumber(
    data['current']?.['wind_speed_10m']
  );

  // OpenWeather fournit la vitesse en m/s.
  if (value === null && data['wind']?.['speed'] != null) {
    const speed = toNumber(data['wind']['speed']);
    value = speed === null ? null : speed * 3.6;
  }

  return value ?? '—';
}

/** Extraction des précipitations. */
function precipitation(row: Row): number | string {
  const data = parsePayload(row['payload']);

  const value = toNumber(
    data['current']?.['precipitation'] ??
    data['rain']?.['1h'] ??
    data['snow']?.['1h']
  );

  return value ?? '—';
}

/**
 * Prépare les données météo pour le formulaire de modification.
 */
function getMetrics(row: Row): Row {
  return {
    temperature:
      temperature(row) === '—' ? null : temperature(row),

    humidity:
      humidity(row) === '—' ? null : humidity(row),

    windSpeed:
      windSpeed(row) === '—' ? null : windSpeed(row),

    precipitation:
      precipitation(row) === '—' ? null : precipitation(row),
  };
}

/**
 * Reconstruit le JSON après modification.
 * Les propriétés non concernées sont conservées.
 */
function updatePayload(row: Row, value: Row): string {
  const data = parsePayload(row['payload']);

  const current = data['current'];
  const isOpenMeteo = !!current;

  const temperatureValue = toNumber(value['temperature']);
  const humidityValue = toNumber(value['humidity']);
  const windValue = toNumber(value['windSpeed']);
  const precipitationValue = toNumber(value['precipitation']);

  if (isOpenMeteo) {
    if (temperatureValue !== null) {
      current['temperature_2m'] = temperatureValue;
    }

    if (humidityValue !== null) {
      current['relative_humidity_2m'] = humidityValue;
    }

    if (windValue !== null) {
      current['wind_speed_10m'] = windValue;
    }

    if (precipitationValue !== null) {
      current['precipitation'] = precipitationValue;
    }
  } else {
    data['main'] ??= {};
    data['wind'] ??= {};

    if (temperatureValue !== null) {
      data['main']['temp'] = temperatureValue;
    }

    if (humidityValue !== null) {
      data['main']['humidity'] = humidityValue;
    }

    if (windValue !== null) {
      // Conversion km/h vers m/s pour OpenWeather.
      data['wind']['speed'] = windValue / 3.6;
    }

    if (precipitationValue !== null) {
      if (data['snow']) {
        data['snow']['1h'] = precipitationValue;
      } else {
        data['rain'] ??= {};
        data['rain']['1h'] = precipitationValue;
      }
    }
  }

  return JSON.stringify(data);
}

export function ingestionTables(service: IngestionService): TableConfig[] {

  // Tableau des observations météo.
  const observations = (rows: () => Row[]): TableConfig => ({
    key: 'observations',
    title: 'Observations météo',
    idKey: 'idObservation',

    columns: [
      {
        key: 'zoneId',
        label: 'Zone',
        value: (r) => service.zoneName(r['zoneId']),
      },
      {
        key: 'temperature',
        label: 'Température (°C)',
        value: temperature,
      },
      {
        key: 'humidity',
        label: 'Humidité (%)',
        value: humidity,
      },
      {
        key: 'windSpeed',
        label: 'Vent (km/h)',
        value: windSpeed,
      },
      {
        key: 'precipitation',
        label: 'Précipitations (mm)',
        value: precipitation,
      },
      {
        key: 'dateReception',
        label: 'Reçue le',
        type: 'datetime',
      },
    ],

    // Ajout des mesures extraites pour préremplir le formulaire.
    rows: () =>
      rows().map((row) => ({
        ...row,
        ...getMetrics(row),
      })),

    updateLabel: 'Corriger',

    // Formulaire de correction avec des champs numériques.
    fields: [
      {
        key: 'temperature',
        label: 'Température (°C)',
        type: 'number',
        min: -100,
        max: 100,
      },
      {
        key: 'humidity',
        label: 'Humidité (%)',
        type: 'number',
        min: 0,
        max: 100,
      },
      {
        key: 'windSpeed',
        label: 'Vitesse du vent (km/h)',
        type: 'number',
        min: 0,
      },
      {
        key: 'precipitation',
        label: 'Précipitations (mm)',
        type: 'number',
        min: 0,
      },
    ],

    // Reconstruction du JSON avant l'envoi au backend.
    update: (row, value) =>
      service.updateObservation(
        row['idObservation'],
        updatePayload(row, value)
      ),

    remove: (row) =>
      service.removeObservation(row['idObservation']),
  });

  // Tableau des erreurs d'une collecte.
  const errors = (job: Row): TableConfig => ({
    key: 'errors',
    title: 'Erreurs',
    idKey: 'idError',

    columns: [
      { key: 'message', label: 'Message' },
      { key: 'codeHttp', label: 'Code HTTP' },
      { key: 'dateErreur', label: 'Date', type: 'datetime' },
      { key: 'traite', label: 'Traitée', type: 'bool' },
    ],

    rows: () =>
      service.errors.all().filter(
        (e) => e.idJob === job['idJob']
      ),

    actions: [
      {
        label: 'Marquer traitée',
        show: (r) => !r['traite'],
        run: (r) =>
          service.markErrorProcessed(r['idError'], true),
      },
    ],

    remove: (row) =>
      service.removeError(row['idError']),
  });

  // Tableau des collectes d'une source.
  const jobs = (provider: Row): TableConfig => ({
    key: 'jobs',
    title: 'Collectes',
    idKey: 'idJob',

    columns: [
      { key: 'dateDebut', label: 'Début', type: 'datetime' },
      { key: 'dateFin', label: 'Fin', type: 'datetime' },
      { key: 'statut', label: 'Statut', type: 'badge' },
      { key: 'nbObservations', label: 'Observations' },
    ],

    rows: () =>
      service.jobs.all().filter(
        (j) => j.idProvider === provider['idProvider']
      ),

    remove: (row) =>
      service.removeJob(row['idJob']),

    children: (job) => [
      observations(() =>
        service.observations.all().filter(
          (o) => o.idJob === job['idJob']
        )
      ),
      errors(job),
    ],
  });

  return [
    // Gestion des sources.
    {
      key: 'providers',
      title: 'Sources',
      idKey: 'idProvider',

      columns: [
        { key: 'nom', label: 'Nom' },
        { key: 'urlBase', label: 'URL' },
        { key: 'frequenceSecondes', label: 'Fréquence (s)' },
        { key: 'actif', label: 'Active', type: 'bool' },
      ],

      rows: () => service.providers.all(),

      fields: [
        {
          key: 'nom',
          label: 'Nom',
          type: 'text',
          required: true,
        },
        {
          key: 'urlBase',
          label: 'URL de base',
          type: 'text',
          required: true,
        },
        {
          key: 'frequenceSecondes',
          label: 'Fréquence en secondes',
          type: 'number',
          required: true,
          min: 10,
        },
        {
          key: 'actif',
          label: 'Active',
          type: 'checkbox',
        },
      ],

      create: (value) =>
        service.createProvider(value),

      update: (row, value) =>
        service.updateProvider(row['idProvider'], value),

      remove: (row) =>
        service.removeProvider(row['idProvider']),

      actions: [
        {
          label: 'Suspendre',
          show: (r) => r['actif'],
          run: (r) =>
            service.updateProvider(
              r['idProvider'],
              { ...r, actif: false }
            ),
        },
        {
          label: 'Activer',
          show: (r) => !r['actif'],
          run: (r) =>
            service.updateProvider(
              r['idProvider'],
              { ...r, actif: true }
            ),
        },
        {
          label: 'Lancer une collecte',
          show: (r) => r['actif'],
          run: (r) =>
            service.launchJob(r['idProvider']),
        },
      ],

      children: (provider) => [jobs(provider)],
    },

    // Gestion des zones surveillées.
    {
      key: 'zones',
      title: 'Zones surveillées',
      idKey: 'idZone',

      columns: [
        { key: 'nom', label: 'Nom' },
        { key: 'latitude', label: 'Latitude' },
        { key: 'longitude', label: 'Longitude' },
        { key: 'actif', label: 'Active', type: 'bool' },
      ],

      rows: () => service.zones.all(),

      fields: [
        {
          key: 'nom',
          label: 'Nom',
          type: 'text',
          required: true,
        },
        {
          key: 'latitude',
          label: 'Latitude',
          type: 'number',
          required: true,
          min: -90,
          max: 90,
        },
        {
          key: 'longitude',
          label: 'Longitude',
          type: 'number',
          required: true,
          min: -180,
          max: 180,
        },
        {
          key: 'actif',
          label: 'Active',
          type: 'checkbox',
        },
      ],

      create: (value) =>
        service.createZone(value),

      update: (row, value) =>
        service.updateZone(row['idZone'], value),

      remove: (row) =>
        service.removeZone(row['idZone']),

      children: (zone) => [
        observations(() =>
          service.observations.all().filter(
            (o) => o.zoneId === zone['idZone']
          )
        ),
      ],
    },
  ];
}

