import { ZONE_FIELD, zoneName, zonePosition } from '../../../shared/data/zones';
import { FieldConfig, Row, TableConfig, enumOptions } from '../../../shared/models/table-config';
import { TypeApi } from '../models/ingestion.models';
import { IngestionService } from '../services/ingestion.service';
import { correctPayload, weatherOf } from '../weather';

const ACTIVE_FIELD: FieldConfig = { key: 'actif', label: 'Active', type: 'checkbox' };

export function ingestionTables(service: IngestionService): TableConfig[] {
  const observations = (rows: () => Row[]): TableConfig => ({
    key: 'observations',
    title: 'Observations météo',
    idKey: 'idObservation',
    columns: [
      { key: 'zoneId', label: 'Zone', value: (r) => service.zoneName(r['zoneId']) },
      { key: 'temperature', label: 'Température (°C)' },
      { key: 'humidity', label: 'Humidité (%)' },
      { key: 'windSpeed', label: 'Vent (km/h)', value: (r) => r['windSpeed']?.toFixed(1) },
      { key: 'precipitation', label: 'Précipitations (mm)' },
      { key: 'dateReception', label: 'Reçue le', type: 'datetime' },
    ],
    rows: () => rows().map((r) => ({ ...r, ...weatherOf(r['payload']) })),
    updateLabel: 'Corriger',
    fields: [
      { key: 'temperature', label: 'Température (°C)', type: 'number', min: -100, max: 100 },
      { key: 'humidity', label: 'Humidité (%)', type: 'number', min: 0, max: 100 },
      { key: 'windSpeed', label: 'Vent (km/h)', type: 'number', min: 0 },
      { key: 'precipitation', label: 'Précipitations (mm)', type: 'number', min: 0 },
    ],
    update: (row, value) => service.observations.update(row['idObservation'], { payload: correctPayload(row['payload'], value) }),
    remove: (row) => service.observations.remove(row['idObservation']),
  });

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
    rows: () => service.errors.all().filter((e) => e.idJob === job['idJob']),
    actions: [
      { label: 'Marquer traitée', show: (r) => !r['traite'], run: (r) => service.markErrorProcessed(r['idError']) },
    ],
    remove: (row) => service.errors.remove(row['idError']),
  });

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
    rows: () => service.jobs.all().filter((j) => j.idProvider === provider['idProvider']),
    remove: (row) => service.jobs.remove(row['idJob']),
    children: (job) => [observations(() => service.observations.all().filter((o) => o.idJob === job['idJob'])), errors(job)],
  });

  return [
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
        { key: 'nom', label: 'Nom', type: 'text', required: true },
        { key: 'urlBase', label: 'URL de base', type: 'text', required: true },
        { key: 'typeApi', label: 'Type d’API', type: 'select', required: true, options: enumOptions(TypeApi) },
        { key: 'frequenceSecondes', label: 'Fréquence en secondes', type: 'number', required: true, min: 300, integer: true,
          hint: '1800 = toutes les 30 minutes. Open-Meteo limite le nombre d’appels par jour.' },
        ACTIVE_FIELD,
      ],
      create: (value) => service.providers.add(value),
      update: (row, value) => service.providers.update(row['idProvider'], value),
      remove: (row) => service.providers.remove(row['idProvider']),
      actions: [
        { label: 'Suspendre', show: (r) => r['actif'], run: (r) => service.providers.update(r['idProvider'], { actif: false }) },
        { label: 'Activer', show: (r) => !r['actif'], run: (r) => service.providers.update(r['idProvider'], { actif: true }) },
        { label: 'Lancer une collecte', show: (r) => r['actif'], run: (r) => service.launchJob(r['idProvider']) },
      ],
      children: (provider) => [jobs(provider)],
    },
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
        { key: 'nom', label: 'Nom', type: 'text', required: true },
        { key: 'latitude', label: 'Latitude', type: 'number', required: true, min: -90, max: 90 },
        { key: 'longitude', label: 'Longitude', type: 'number', required: true, min: -180, max: 180 },
        ACTIVE_FIELD,
      ],
      createFields: [{ ...ZONE_FIELD, key: 'idZone' }, ACTIVE_FIELD],
      create: (value) => service.zones.add({ ...value, nom: zoneName(value['idZone']), ...zonePosition(value['idZone']) }),
      update: (row, value) => service.zones.update(row['idZone'], value),
      remove: (row) => service.zones.remove(row['idZone']),
      children: (zone) => [observations(() => service.observations.all().filter((o) => o.zoneId === zone['idZone']))],
    },
  ];
}
