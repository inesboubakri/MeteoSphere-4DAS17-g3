import { Row, TableConfig, enumOptions, toLabel } from '../../../shared/models/table-config';
import { StatutStation, TypeCapteur, TypeIntervention } from '../models/station.models';
import { StationsService } from '../services/stations.service';

export function stationsTables(service: StationsService): TableConfig[] {
  // Pas de « create » : les mesures sont créées par les capteurs.
  const measurements = (sensor: Row): TableConfig => ({
    key: 'measurements',
    title: `Mesures — ${toLabel(sensor['type'])}`,
    idKey: 'idMeasurement',
    columns: [
      { key: 'valeur', label: 'Valeur' },
      { key: 'unite', label: 'Unité' },
      { key: 'timestamp', label: 'Date', type: 'datetime' },
    ],
    rows: () => service.measurementsOf(sensor['idSensor']),
    updateLabel: 'Corriger',
    fields: [{ key: 'valeur', label: 'Valeur corrigée', type: 'number', required: true }],
    update: (row, value) => service.measurements.update(row['idMeasurement'], value),
    remove: (row) => service.measurements.remove(row['idMeasurement']),
  });

  const sensors = (station: Row): TableConfig => ({
    key: 'sensors',
    title: 'Capteurs',
    idKey: 'idSensor',
    columns: [
      { key: 'type', label: 'Type', value: (r) => toLabel(r['type']) },
      { key: 'unite', label: 'Unité' },
      { key: 'statut', label: 'Statut', type: 'badge' },
    ],
    rows: () => service.sensorsOf(station['idStation']),
    fields: [
      { key: 'type', label: 'Type', type: 'select', required: true, options: enumOptions(TypeCapteur) },
      { key: 'unite', label: 'Unité', type: 'text', required: true },
      { key: 'statut', label: 'Statut', type: 'select', required: true, options: enumOptions(StatutStation) },
    ],
    create: (value) => service.sensors.add({ ...value, idStation: station['idStation'] }),
    update: (row, value) => service.sensors.update(row['idSensor'], value),
    remove: (row) => service.removeSensor(row['idSensor']),
    children: (sensor) => [measurements(sensor)],
  });

  const interventions = (station: Row): TableConfig => ({
    key: 'interventions',
    title: 'Interventions de maintenance',
    idKey: 'idIntervention',
    columns: [
      { key: 'type', label: 'Type', value: (r) => toLabel(r['type']) },
      { key: 'dateIntervention', label: 'Date', type: 'date' },
      { key: 'technicien', label: 'Technicien' },
      { key: 'description', label: 'Description' },
    ],
    rows: () => service.interventions.all().filter((i) => i.idStation === station['idStation']),
    fields: [
      { key: 'type', label: 'Type', type: 'select', required: true, options: enumOptions(TypeIntervention) },
      { key: 'dateIntervention', label: 'Date', type: 'date', required: true },
      { key: 'technicien', label: 'Technicien', type: 'text', required: true },
      { key: 'description', label: 'Description', type: 'textarea' },
    ],
    create: (value) => service.interventions.add({ ...value, idStation: station['idStation'] }),
    update: (row, value) => service.interventions.update(row['idIntervention'], value),
    remove: (row) => service.interventions.remove(row['idIntervention']),
  });

  return [
    {
      key: 'stations',
      title: 'Stations',
      idKey: 'idStation',
      columns: [
        { key: 'nom', label: 'Nom' },
        { key: 'zoneId', label: 'Zone' },
        { key: 'statut', label: 'Statut', type: 'badge' },
      ],
      rows: () => service.stations.all(),
      fields: [
        { key: 'nom', label: 'Nom', type: 'text', required: true },
        { key: 'zoneId', label: 'Zone', type: 'text', required: true },
        { key: 'latitude', label: 'Latitude', type: 'number', required: true, min: -90, max: 90 },
        { key: 'longitude', label: 'Longitude', type: 'number', required: true, min: -180, max: 180 },
        { key: 'statut', label: 'Statut', type: 'select', required: true, options: enumOptions(StatutStation) },
      ],
      create: (value) => service.stations.add(value),
      update: (row, value) => service.stations.update(row['idStation'], value),
      remove: (row) => service.removeStation(row['idStation']),
      children: (station) => [sensors(station), interventions(station)],
    },
  ];
}
