import { Row, TableConfig, enumOptions, toLabel } from '../../../shared/models/table-config';
import { TypePrevision } from '../models/forecast.models';
import { ForecastsService } from '../services/forecasts.service';

/** Les prévisions en cours et à venir d'abord, puis les anciennes, de la plus récente à la plus vieille. */
export function currentFirst<T extends { dateCible: string }>(list: T[], now = Date.now()): T[] {
  const time = (f: T) => Date.parse(f.dateCible);
  const isCurrent = (f: T) => time(f) > now - 3600e3;
  return [...list].sort((a, b) => Number(isCurrent(b)) - Number(isCurrent(a)) || (isCurrent(a) ? time(a) - time(b) : time(b) - time(a)));
}

export function forecastsTables(service: ForecastsService): TableConfig[] {
  const forecasts = (city: Row): TableConfig => ({
    key: 'forecasts',
    title: 'Prévisions',
    idKey: 'idForecast',
    columns: [
      { key: 'dateCible', label: 'Date cible', type: 'datetime' },
      { key: 'typePrevision', label: 'Type', value: (r) => toLabel(r['typePrevision']) },
      { key: 'temperature', label: '°C prévus' },
      { key: 'temperatureCorrigee', label: '°C corrigés' },
      { key: 'humidite', label: 'Humidité %' },
      { key: 'vitesseVent', label: 'Vent km/h' },
      { key: 'precipitation', label: 'Pluie mm' },
      { key: 'idModel', label: 'Modèle', value: (r) => service.modelName(r['idModel']) },
    ],
    rows: () => currentFirst(service.forecasts.all().filter((f) => f.idCity === city['idCity'])),
    updateLabel: 'Corriger',
    actions: [{
      label: 'Évaluer le modèle',
      // Comparer demande une mesure à la même heure : pas de bouton sur les prévisions des jours passés
      show: (r) => !!r['idModel'] && r['typePrevision'] === TypePrevision.HORAIRE && Date.parse(r['dateCible']) >= new Date().setHours(0, 0, 0, 0),
      run: (r) => service.recalculate(r['idCity'], r['idModel']),
    }],
    fields: [
      { key: 'idModel', label: 'Modèle', type: 'select', required: true,
        options: service.models.all().map((m) => ({ value: m.idModel, label: m.nom })) },
      { key: 'idCondition', label: 'Condition', type: 'select', required: true,
        options: service.conditions.all().map((c) => ({ value: c.idCondition, label: c.libelle })) },
      { key: 'typePrevision', label: 'Type', type: 'select', required: true, options: enumOptions(TypePrevision) },
      { key: 'dateEmission', label: 'Date d’émission', type: 'datetime-local', required: true },
      { key: 'dateCible', label: 'Date cible', type: 'datetime-local', required: true, notBefore: 'dateEmission' },
      { key: 'temperature', label: 'Température (°C)', type: 'number', required: true },
      { key: 'humidite', label: 'Humidité (%)', type: 'number', required: true, min: 0, max: 100 },
      { key: 'vitesseVent', label: 'Vent (km/h)', type: 'number', required: true, min: 0 },
      { key: 'pression', label: 'Pression (hPa)', type: 'number', required: true, min: 800, max: 1100 },
      { key: 'precipitation', label: 'Précipitations (mm)', type: 'number', required: true, min: 0 },
    ],
    create: (value) => service.forecasts.add({ ...value, idCity: city['idCity'] }),
    update: (row, value) => service.forecasts.update(row['idForecast'], value),
    remove: (row) => service.forecasts.remove(row['idForecast']),
  });

  const accuracy = (model: Row): TableConfig => ({
    key: 'accuracy',
    title: 'Précision du modèle',
    idKey: 'idAccuracy',
    columns: [
      { key: 'cityId', label: 'Ville', value: (r) => service.cityName(r['cityId']) },
      { key: 'dateEvaluation', label: 'Évaluée le', type: 'date' },
      { key: 'erreurMoyenne', label: 'Erreur moyenne' },
      { key: 'tauxPrecision', label: 'Précision %' },
    ],
    rows: () => service.accuracies.all().filter((a) => a.idModel === model['idModel']),
    actions: [{ label: 'Recalculer', run: (r) => service.recalculate(r['cityId'], r['idModel']) }],
    remove: (row) => service.accuracies.remove(row['idAccuracy']),
  });

  return [
    {
      key: 'cities',
      title: 'Villes',
      idKey: 'idCity',
      columns: [
        { key: 'nom', label: 'Nom' },
        { key: 'pays', label: 'Pays' },
        { key: 'zoneId', label: 'Zone' },
      ],
      rows: () => service.cities.all(),
      fields: [
        { key: 'nom', label: 'Nom', type: 'text', required: true },
        { key: 'pays', label: 'Pays', type: 'text', required: true },
        { key: 'zoneId', label: 'Zone', type: 'text', required: true },
        { key: 'latitude', label: 'Latitude', type: 'number', required: true, min: -90, max: 90 },
        { key: 'longitude', label: 'Longitude', type: 'number', required: true, min: -180, max: 180 },
      ],
      create: (value) => service.cities.add(value),
      update: (row, value) => service.cities.update(row['idCity'], value),
      actions: [{ label: 'Importer la météo', run: (r) => service.importer(r['idCity']) }],
      remove: (row) => service.cities.remove(row['idCity']),
      children: (city) => [forecasts(city)],
    },
    {
      key: 'models',
      title: 'Modèles',
      idKey: 'idModel',
      columns: [
        { key: 'nom', label: 'Nom' },
        { key: 'version', label: 'Version' },
        { key: 'description', label: 'Description' },
      ],
      rows: () => service.models.all(),
      fields: [
        { key: 'nom', label: 'Nom', type: 'text', required: true },
        { key: 'version', label: 'Version', type: 'text', required: true },
        { key: 'description', label: 'Description', type: 'textarea' },
      ],
      create: (value) => service.models.add(value),
      update: (row, value) => service.models.update(row['idModel'], value),
      remove: (row) => service.models.remove(row['idModel']),
      children: (model) => [accuracy(model)],
    },
    {
      key: 'conditions',
      title: 'Conditions météo',
      idKey: 'idCondition',
      columns: [
        { key: 'icone', label: 'Icône' },
        { key: 'code', label: 'Code' },
        { key: 'libelle', label: 'Libellé' },
      ],
      rows: () => service.conditions.all(),
      fields: [
        { key: 'code', label: 'Code', type: 'text', required: true },
        { key: 'libelle', label: 'Libellé', type: 'text', required: true },
        { key: 'icone', label: 'Icône (emoji)', type: 'text', required: true },
      ],
      create: (value) => service.conditions.add(value),
      update: (row, value) => service.conditions.update(row['idCondition'], value),
      remove: (row) => service.conditions.remove(row['idCondition']),
    },
    {
      key: 'corrections',
      title: 'Corrections',
      idKey: 'idCorrection',
      columns: [
        { key: 'cityId', label: 'Ville', value: (r) => service.cityName(r['cityId']) },
        { key: 'ecartTemperature', label: 'Écart de température (°C)' },
      ],
      rows: () => service.corrections.all(),
      updateLabel: 'Ajuster',
      fields: [{ key: 'ecartTemperature', label: 'Écart de température (°C)', type: 'number', required: true, min: -10, max: 10 }],
      update: (row, value) => service.corrections.update(row['idCorrection'], value),
      remove: (row) => service.corrections.remove(row['idCorrection']),
    },
  ];
}
