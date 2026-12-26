import { Row, TableConfig, enumOptions, toLabel } from '../../../shared/models/table-config';
import { TypeActivite, TypeDestination } from '../models/trip.models';
import { TripsService } from '../services/trips.service';

/** Tableaux d'administration : catalogue en CRUD, voyages des utilisateurs en lecture et suppression. */
export function tripsTables(service: TripsService): TableConfig[] {
  const climates = (destination: Row): TableConfig => ({
    key: 'climates',
    title: 'Climat par mois',
    idKey: 'idClimate',
    columns: [
      { key: 'mois', label: 'Mois' },
      { key: 'temperatureMoyenne', label: 'Température (°C)' },
      { key: 'pluieMoyenne', label: 'Pluie (mm)' },
      { key: 'ensoleillement', label: 'Soleil (h)' },
      { key: 'scoreSaison', label: 'Score /10' },
    ],
    rows: () => service.climates.all().filter((c) => c.idDestination === destination['idDestination']),
    fields: [
      { key: 'mois', label: 'Mois (1 à 12)', type: 'number', required: true, min: 1, max: 12 },
      { key: 'temperatureMoyenne', label: 'Température moyenne', type: 'number', required: true },
      { key: 'pluieMoyenne', label: 'Pluie moyenne', type: 'number', required: true, min: 0 },
      { key: 'ensoleillement', label: 'Ensoleillement', type: 'number', required: true, min: 0, max: 24 },
      { key: 'scoreSaison', label: 'Score de la saison (0 à 10)', type: 'number', required: true, min: 0, max: 10 },
    ],
    create: (value) => service.climates.add({ ...value, idDestination: destination['idDestination'] }),
    update: (row, value) => service.climates.update(row['idClimate'], value),
    remove: (row) => service.climates.remove(row['idClimate']),
  });

  const tripActivities = (stop: Row): TableConfig => ({
    key: 'tripActivities',
    title: `Activités — ${service.destinationName(stop['idDestination'])}`,
    idKey: 'idTripActivity',
    columns: [
      { key: 'idActivity', label: 'Activité', value: (r) => service.activityName(r['idActivity']) },
      { key: 'jour', label: 'Jour', type: 'date' },
      { key: 'heure', label: 'Heure' },
      { key: 'statut', label: 'Statut', value: (r) => toLabel(r['statut']) },
    ],
    rows: () => service.activitiesOf(stop['idStop']),
    remove: (row) => service.tripActivities.remove(row['idTripActivity']),
  });

  const stops = (trip: Row): TableConfig => ({
    key: 'stops',
    title: 'Étapes',
    idKey: 'idStop',
    columns: [
      { key: 'ordre', label: 'Ordre' },
      { key: 'idDestination', label: 'Destination', value: (r) => service.destinationName(r['idDestination']) },
      { key: 'arrivee', label: 'Arrivée', type: 'date' },
      { key: 'depart', label: 'Départ', type: 'date' },
    ],
    rows: () => service.stopsOf(trip['idTrip']),
    remove: (row) => service.removeStop(row['idStop']),
    children: (stop) => [tripActivities(stop)],
  });

  const packing = (trip: Row): TableConfig => ({
    key: 'packing',
    title: 'Valise',
    idKey: 'idItem',
    columns: [
      { key: 'objet', label: 'Objet' },
      { key: 'categorie', label: 'Catégorie', value: (r) => toLabel(r['categorie']) },
      { key: 'raisonMeteo', label: 'Raison météo' },
      { key: 'coche', label: 'Prêt', type: 'bool' },
    ],
    rows: () => service.packingOf(trip['idTrip']),
    remove: (row) => service.packingItems.remove(row['idItem']),
  });

  return [
    {
      key: 'destinations',
      title: 'Destinations',
      idKey: 'idDestination',
      columns: [
        { key: 'nom', label: 'Nom' },
        { key: 'pays', label: 'Pays' },
        { key: 'type', label: 'Type', value: (r) => toLabel(r['type']) },
        { key: 'description', label: 'Description' },
      ],
      rows: () => service.destinations.all(),
      fields: [
        { key: 'nom', label: 'Nom', type: 'text', required: true },
        { key: 'pays', label: 'Pays', type: 'text', required: true },
        { key: 'latitude', label: 'Latitude', type: 'number', required: true, min: -90, max: 90 },
        { key: 'longitude', label: 'Longitude', type: 'number', required: true, min: -180, max: 180 },
        { key: 'type', label: 'Type', type: 'select', required: true, options: enumOptions(TypeDestination) },
        { key: 'description', label: 'Description', type: 'textarea' },
      ],
      create: (value) => service.destinations.add(value),
      update: (row, value) => service.destinations.update(row['idDestination'], value),
      remove: (row) => service.removeDestination(row['idDestination']),
      children: (destination) => [climates(destination)],
    },
    {
      key: 'activities',
      title: 'Activités',
      idKey: 'idActivity',
      columns: [
        { key: 'nom', label: 'Nom' },
        { key: 'type', label: 'Type', value: (r) => toLabel(r['type']) },
        { key: 'temperatureMinIdeale', label: 'Temp. idéale', value: (r) => `${r['temperatureMinIdeale']} à ${r['temperatureMaxIdeale']} °C` },
        { key: 'ventMax', label: 'Vent max' },
        { key: 'pluieMax', label: 'Pluie max' },
      ],
      rows: () => service.activities.all(),
      fields: [
        { key: 'nom', label: 'Nom', type: 'text', required: true },
        { key: 'type', label: 'Type', type: 'select', required: true, options: enumOptions(TypeActivite) },
        { key: 'temperatureMinIdeale', label: 'Température idéale minimale', type: 'number', required: true },
        { key: 'temperatureMaxIdeale', label: 'Température idéale maximale', type: 'number', required: true },
        { key: 'ventMax', label: 'Vent maximal (km/h)', type: 'number', required: true, min: 0 },
        { key: 'pluieMax', label: 'Pluie maximale (mm)', type: 'number', required: true, min: 0 },
      ],
      create: (value) => service.activities.add(value),
      update: (row, value) => service.activities.update(row['idActivity'], value),
      remove: (row) => service.removeActivity(row['idActivity']),
    },
    {
      key: 'trips',
      title: 'Voyages des utilisateurs',
      idKey: 'idTrip',
      columns: [
        { key: 'titre', label: 'Titre' },
        { key: 'userId', label: 'Utilisateur n°' },
        { key: 'dateDebut', label: 'Début', type: 'date' },
        { key: 'dateFin', label: 'Fin', type: 'date' },
        { key: 'statut', label: 'Statut', type: 'badge' },
        { key: 'scoreMeteo', label: 'Score météo' },
      ],
      rows: () => service.trips.all(),
      remove: (row) => service.removeTrip(row['idTrip']),
      children: (trip) => [stops(trip), packing(trip)],
    },
  ];
}
