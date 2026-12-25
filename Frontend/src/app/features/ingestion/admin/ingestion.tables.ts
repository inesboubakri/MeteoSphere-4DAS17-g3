import { Row, TableConfig } from '../../../shared/models/table-config';
import { IngestionService } from '../services/ingestion.service';

export function ingestionTables(service: IngestionService): TableConfig[] {
  const observations = (rows: () => Row[]): TableConfig => ({
    key: 'observations',
    title: 'Observations brutes',
    idKey: 'idObservation',
    columns: [
      { key: 'zoneId', label: 'Zone', value: (r) => service.zoneName(r['zoneId']) },
      { key: 'payload', label: 'Données' },
      { key: 'dateReception', label: 'Reçue le', type: 'datetime' },
    ],
    rows,
    updateLabel: 'Corriger',
    fields: [{ key: 'payload', label: 'Données (JSON)', type: 'textarea', required: true }],
    update: (row, value) => service.observations.update(row['idObservation'], value),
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
      { label: 'Marquer traitée', show: (r) => !r['traite'], run: (r) => service.errors.update(r['idError'], { traite: true }) },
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
    remove: (row) => service.removeJob(row['idJob']),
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
        { key: 'frequenceSecondes', label: 'Fréquence en secondes', type: 'number', required: true, min: 10 },
        { key: 'actif', label: 'Active', type: 'checkbox' },
      ],
      create: (value) => service.providers.add(value),
      update: (row, value) => service.providers.update(row['idProvider'], value),
      remove: (row) => service.removeProvider(row['idProvider']),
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
        { key: 'actif', label: 'Active', type: 'checkbox' },
      ],
      create: (value) => service.zones.add(value),
      update: (row, value) => service.zones.update(row['idZone'], value),
      remove: (row) => service.removeZone(row['idZone']),
      children: (zone) => [observations(() => service.observations.all().filter((o) => o.zoneId === zone['idZone']))],
    },
  ];
}
