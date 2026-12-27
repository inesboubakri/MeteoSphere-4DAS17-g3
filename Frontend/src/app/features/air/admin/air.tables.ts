import { Row, TableConfig, enumOptions, toLabel } from '../../../shared/models/table-config';
import { IndiceQualiteAir, ProfilSante, TypeSourcePollution, TypeZone } from '../models/air.models';
import { AirService } from '../services/air.service';

export function airTables(service: AirService): TableConfig[] {
  const sources = (zone: Row): TableConfig => ({
    key: 'sources',
    title: 'Sources de pollution',
    idKey: 'idSource',
    columns: [
      { key: 'nom', label: 'Nom' },
      { key: 'type', label: 'Type', value: (r) => toLabel(r['type']) },
      { key: 'typeEmission', label: 'Émission' },
    ],
    rows: () => service.sources.all().filter((s) => s.idZone === zone['idZone']),
    fields: [
      { key: 'nom', label: 'Nom', type: 'text', required: true },
      { key: 'type', label: 'Type', type: 'select', required: true, options: enumOptions(TypeSourcePollution) },
      { key: 'typeEmission', label: 'Type d’émission', type: 'text', required: true },
      { key: 'latitude', label: 'Latitude', type: 'number', required: true, min: -90, max: 90 },
      { key: 'longitude', label: 'Longitude', type: 'number', required: true, min: -180, max: 180 },
    ],
    create: (value) => service.sources.add({ ...value, idZone: zone['idZone'] }),
    update: (row, value) => service.sources.update(row['idSource'], value),
    remove: (row) => service.sources.remove(row['idSource']),
  });

  const readings = (zone: Row): TableConfig => ({
    key: 'readings',
    title: 'Relevés',
    idKey: 'idReading',
    columns: [
      { key: 'idPollutant', label: 'Polluant', value: (r) => service.pollutantName(r['idPollutant']) },
      { key: 'concentration', label: 'Concentration' },
      { key: 'indice', label: 'Indice', type: 'badge' },
      { key: 'source', label: 'Source' },
      { key: 'dateMesure', label: 'Mesuré le', type: 'datetime' },
    ],
    rows: () => service.readings.all().filter((r) => r.idZone === zone['idZone']),
    updateLabel: 'Corriger',
    fields: [
      { key: 'concentration', label: 'Concentration', type: 'number', required: true, min: 0 },
      { key: 'indice', label: 'Indice', type: 'select', required: true, options: enumOptions(IndiceQualiteAir) },
    ],
    update: (row, value) => service.readings.update(row['idReading'], value),
    remove: (row) => service.readings.remove(row['idReading']),
  });

  const advices = (pollutant: Row): TableConfig => ({
    key: 'advices',
    title: 'Conseils santé',
    idKey: 'idAdvice',
    columns: [
      { key: 'niveau', label: 'Niveau', type: 'badge' },
      { key: 'profil', label: 'Profil', value: (r) => toLabel(r['profil']) },
      { key: 'message', label: 'Message' },
    ],
    rows: () => service.advices.all().filter((a) => a.idPollutant === pollutant['idPollutant']),
    fields: [
      { key: 'niveau', label: 'Niveau', type: 'select', required: true, options: enumOptions(IndiceQualiteAir) },
      { key: 'profil', label: 'Profil', type: 'select', required: true, options: enumOptions(ProfilSante) },
      { key: 'message', label: 'Message', type: 'textarea', required: true },
    ],
    create: (value) => service.advices.add({ ...value, idPollutant: pollutant['idPollutant'] }),
    update: (row, value) => service.advices.update(row['idAdvice'], value),
    remove: (row) => service.advices.remove(row['idAdvice']),
  });

  return [
    {
      key: 'zones',
      title: 'Zones',
      idKey: 'idZone',
      columns: [
        { key: 'nom', label: 'Nom' },
        { key: 'type', label: 'Type', value: (r) => toLabel(r['type']) },
        { key: 'latitude', label: 'Latitude' },
        { key: 'longitude', label: 'Longitude' },
      ],
      rows: () => service.zones.all(),
      fields: [
        { key: 'nom', label: 'Nom', type: 'text', required: true },
        { key: 'type', label: 'Type', type: 'select', required: true, options: enumOptions(TypeZone) },
        { key: 'latitude', label: 'Latitude', type: 'number', required: true, min: -90, max: 90 },
        { key: 'longitude', label: 'Longitude', type: 'number', required: true, min: -180, max: 180 },
      ],
      create: (value) => service.zones.add(value),
      update: (row, value) => service.zones.update(row['idZone'], value),
      remove: (row) => service.removeZone(row['idZone']),
      children: (zone) => [sources(zone), readings(zone)],
    },
    {
      key: 'pollutants',
      title: 'Polluants et seuils',
      idKey: 'idPollutant',
      columns: [
        { key: 'symbole', label: 'Symbole' },
        { key: 'nom', label: 'Nom' },
        { key: 'seuilAlerte', label: 'Seuil d’alerte' },
        { key: 'unite', label: 'Unité' },
      ],
      rows: () => service.pollutants.all(),
      fields: [
        { key: 'nom', label: 'Nom', type: 'text', required: true },
        { key: 'symbole', label: 'Symbole', type: 'text', required: true },
        { key: 'unite', label: 'Unité', type: 'text', required: true },
        { key: 'seuilAlerte', label: 'Seuil d’alerte', type: 'number', required: true, min: 0 },
        { key: 'effetsSante', label: 'Effets sur la santé', type: 'textarea' },
      ],
      create: (value) => service.pollutants.add(value),
      update: (row, value) => service.pollutants.update(row['idPollutant'], value),
      remove: (row) => service.removePollutant(row['idPollutant']),
      children: (pollutant) => [advices(pollutant)],
    },
    {
      key: 'profiles',
      title: 'Profils santé',
      idKey: 'idCache',
      columns: [
        { key: 'userId', label: 'Utilisateur n°' },
        { key: 'dateMiseAJour', label: 'Mis à jour le', type: 'datetime' },
      ],
      rows: () => service.profiles.all(),
      // Suppression sur demande de l'utilisateur uniquement.
      remove: (row) => service.profiles.remove(row['idCache']),
    },
    {
      key: 'statistics',
      title: 'Statistiques anonymes',
      idKey: 'profil',
      columns: [
        { key: 'profil', label: 'Profil', value: (r) => toLabel(r['profil']) },
        { key: 'total', label: 'Nombre de personnes' },
      ],
      rows: () =>
        Object.values(ProfilSante).map((profil) => ({
          profil,
          total: service.profiles.all().filter((p) => p.profil === profil).length,
        })),
    },
  ];
}
