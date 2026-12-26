import { FieldConfig, Row, TableConfig, enumOptions, toLabel } from '../../../shared/models/table-config';
import { REGLES_NOM, REGLES_PHRASE, champsSource, erreurDateMesure, existe, simplifier } from '../air.rules';
import { HealthAdvice, IndiceQualiteAir, ProfilSante, SituationSante, SourceReleve, StatutConseil, raisons } from '../models/air.models';
import { AirService } from '../services/air.service';
import { linkedPollutants } from '../linked-pollutants.table';

export function airTables(service: AirService): TableConfig[] {
  // « get options » : la liste est relue à chaque affichage, donc à jour après le chargement.
  const zoneField: FieldConfig = {
    key: 'zoneId', label: 'Zone', type: 'select', required: true,
    get options() {
      return service.zones.all().map((z) => ({ value: z.id, label: z.nom }));
    },
  };
  const pollutantField: FieldConfig = {
    key: 'pollutantId', label: 'Polluant', type: 'select', required: true,
    get options() {
      return service.pollutants.all().map((p) => ({ value: p.id, label: `${p.symbole} (${p.unite})` }));
    },
  };

  /** Zone d'une source : affecter ou désaffecter. */
  const sourceZone = (source: Row): TableConfig => ({
    key: 'zone',
    title: 'Zone de la source',
    idKey: 'id',
    columns: [
      { key: 'nom', label: 'Nom' },
      { key: 'type', label: 'Type', value: (r) => toLabel(r['type']) },
    ],
    rows: () => service.zones.all().filter((z) => z.id === source['zoneId']),
    fields: [zoneField],
    createLabel: 'Affecter à une zone',
    create: (value) => service.affecterZone(source['id'], value['zoneId']),
    removeLabel: 'Désaffecter',
    remove: () => service.desaffecterZone(source['id']),
  });

  /** zoneFixe : ajout depuis une zone ; sinon la zone est choisie dans le formulaire. */
  const sourceFields = (zoneFixe?: Row) => champsSource(() => service.pollutants.all(), (form, row) => {
    const zoneId = zoneFixe?.['id'] ?? form['zoneId'] ?? row?.['zoneId'];
    return { zone: service.zones.find(zoneId), autres: service.sources.all().filter((s) => s.zoneId === zoneId && s.id !== row?.['id']) };
  });

  const sources = (zone: Row): TableConfig => ({
    key: 'sources',
    title: 'Sources de pollution',
    idKey: 'id',
    columns: [
      { key: 'nom', label: 'Nom' },
      { key: 'type', label: 'Type', value: (r) => toLabel(r['type']) },
      { key: 'typeEmission', label: 'Émission' },
    ],
    rows: () => service.sources.all().filter((s) => s.zoneId === zone['id']),
    fields: sourceFields(zone),
    create: (value) => service.sources.add({ ...value, zoneId: zone['id'] }),
    update: (row, value) => service.sources.update(row['id'], value),
    remove: (row) => service.sources.remove(row['id']),
  });

  const concentrationField: FieldConfig = { key: 'concentration', label: 'Concentration', type: 'number', required: true, min: 0, max: 100000 };

  const readings = (zone: Row): TableConfig => ({
    key: 'readings',
    title: 'Relevés',
    idKey: 'id',
    columns: [
      { key: 'pollutantId', label: 'Polluant', value: (r) => service.pollutantName(r['pollutantId']) },
      { key: 'concentration', label: 'Concentration' },
      { key: 'indice', label: 'Indice', type: 'badge' },
      { key: 'seuilDepasse', label: 'Seuil dépassé', type: 'bool' },
      { key: 'source', label: 'Source' },
      { key: 'dateMesure', label: 'Mesuré le', type: 'datetime' },
    ],
    rows: () => service.releves(zone['id']),
    createFields: [
      pollutantField,
      concentrationField,
      { key: 'dateMesure', label: 'Mesuré le', type: 'datetime-local', required: true, check: erreurDateMesure },
      { key: 'source', label: 'Source', type: 'select', required: true, options: enumOptions(SourceReleve) },
      { key: 'indice', label: 'Indice', type: 'select', options: enumOptions(IndiceQualiteAir), emptyLabel: 'Calculé par le serveur' },
    ],
    create: (value) => service.readings.add({ ...value, zoneId: zone['id'] }),
    updateLabel: 'Corriger',
    fields: [
      concentrationField,
      { key: 'indice', label: 'Indice', type: 'select', required: true, options: enumOptions(IndiceQualiteAir) },
    ],
    update: (row, value) => service.readings.update(row['id'], { ...row, ...value }),
    remove: (row) => service.readings.remove(row['id']),
  });

  const AGE: Partial<FieldConfig> = { type: 'number', min: 0, max: 120, integer: true };
  const adviceFields: FieldConfig[] = [
    { key: 'niveau', label: 'Niveau de l’air', type: 'select', required: true, options: enumOptions(IndiceQualiteAir) },
    { key: 'profil', label: 'Profil', type: 'select', options: enumOptions(ProfilSante), emptyLabel: 'Tout le monde' },
    { key: 'situation', label: 'Situation', type: 'select', options: enumOptions(SituationSante), emptyLabel: 'Toutes' },
    { key: 'ageMin', label: 'À partir de (ans)', ...AGE } as FieldConfig,
    {
      key: 'ageMax', label: 'Jusqu’à (ans)', ...AGE,
      check: (age, form) => (form['ageMin'] !== null && age < form['ageMin'] ? 'L’âge maximum doit être supérieur à l’âge minimum.' : null),
    } as FieldConfig,
    {
      key: 'message', label: 'Conseil', type: 'textarea', ...REGLES_PHRASE,
      check: (message, form, row) => (service.advices.all().some((a) => a.id !== row?.['id'] && a.niveau === form['niveau']
        && a.profil === form['profil'] && a.situation === form['situation'] && a.pollutantId === (form['pollutantId'] ?? null)
        && simplifier(a.message) === simplifier(message)) ? 'Ce conseil existe déjà pour ce niveau et ces personnes.' : null),
    },
    { key: 'source', label: 'Source du conseil', type: 'text', maxLength: 255 },
  ];
  const pourQui = (r: Row) => raisons(r as HealthAdvice, r['pollutantId'] && service.pollutantName(r['pollutantId'])).join(' · ') || 'Tout le monde';

  return [
    {
      key: 'zones',
      title: 'Zones',
      idKey: 'id',
      columns: [
        { key: 'nom', label: 'Nom' },
        { key: 'type', label: 'Type', value: (r) => toLabel(r['type']) },
        { key: 'origine', label: 'Ajoutée par', value: (r) => (r['origine'] === 'GOUVERNORAT' ? 'Gouvernorat' : toLabel(r['origine'])) },
        { key: 'indice', label: 'Indice', type: 'badge' },
        { key: 'dateMesure', label: 'Dernière mesure', type: 'datetime' },
      ],
      rows: () => service.zones.all().map((z) => {
        const qualite = service.qualite(z.id);
        return { ...z, indice: qualite?.indice, dateMesure: qualite?.dateMesure };
      }),
      // Les boutons ouvrent la page AdminZoneForm, qui contrôle le lieu et les sources.
      create: (value) => service.zones.add(value),
      update: (row, value) => service.zones.update(row['id'], value),
      remove: (row) => service.zones.remove(row['id']),
      actions: [{ label: 'Importer Open-Meteo', run: (row) => service.importerOpenMeteo(row['id']) }],
      children: (zone) => [sources(zone), readings(zone)],
    },
    {
      key: 'all-sources',
      title: 'Sources',
      idKey: 'id',
      columns: [
        { key: 'nom', label: 'Nom' },
        { key: 'type', label: 'Type', value: (r) => toLabel(r['type']) },
        { key: 'zoneId', label: 'Zone', value: (r) => service.zoneName(r['zoneId']) },
        { key: 'pollutantIds', label: 'Polluants émis', value: (r) => r['pollutantIds'].map((id: number) => service.pollutantName(id)).join(', ') },
      ],
      rows: () => service.sources.all(),
      fields: [zoneField, ...sourceFields()],
      create: (value) => service.sources.add(value),
      update: (row, value) => service.sources.update(row['id'], value),
      remove: (row) => service.sources.remove(row['id']),
      children: (source) => [sourceZone(source), linkedPollutants(service, 'pollution-sources', source, 'Polluants émis')],
    },
    {
      key: 'pollutants',
      title: 'Polluants et seuils',
      idKey: 'id',
      columns: [
        { key: 'symbole', label: 'Symbole' },
        { key: 'nom', label: 'Nom' },
        { key: 'seuilAlerte', label: 'Seuil d’alerte' },
        { key: 'unite', label: 'Unité' },
      ],
      rows: () => service.pollutants.all(),
      fields: [
        {
          key: 'nom', label: 'Nom', type: 'text', ...REGLES_NOM,
          check: (nom, _, row) => (existe(service.pollutants.all().filter((p) => p.id !== row?.['id']), nom) ? 'Un polluant porte déjà ce nom.' : null),
        },
        {
          key: 'symbole', label: 'Symbole', type: 'text', required: true, hint: 'Exemples : PM2.5, NO2, O3.',
          pattern: { regex: /^[A-Za-z][A-Za-z0-9.,-]{0,14}$/, message: 'Une lettre, puis lettres, chiffres, point ou tiret : PM2.5, O3…' },
          check: (symbole: string, _, row) => (service.pollutants.all()
            .some((p) => p.id !== row?.['id'] && p.symbole.toLowerCase() === symbole.toLowerCase()) ? `Le polluant ${symbole} existe déjà.` : null),
        },
        {
          key: 'unite', label: 'Unité', type: 'text', required: true, hint: 'µg/m3, mg/m3, ppm ou ppb.',
          pattern: { regex: /^([µμ]g\/m[3³]|mg\/m[3³]|ppm|ppb)$/, message: 'Unité acceptée : µg/m3, mg/m3, ppm ou ppb.' },
        },
        {
          key: 'seuilAlerte', label: 'Seuil d’alerte', type: 'number', required: true, max: 100000,
          check: (seuil) => (seuil > 0 ? null : 'Le seuil doit être supérieur à 0.'),
        },
        { key: 'effetsSante', label: 'Effets sur la santé', type: 'textarea', ...REGLES_PHRASE, required: false },
      ],
      create: (value) => service.pollutants.add(value),
      update: (row, value) => service.pollutants.update(row['id'], value),
      remove: (row) => service.pollutants.remove(row['id']),
    },
    {
      key: 'conseils',
      title: 'Conseils',
      idKey: 'id',
      columns: [
        { key: 'niveau', label: 'Niveau', type: 'badge' },
        { key: 'pourQui', label: 'Pour qui', value: pourQui },
        { key: 'message', label: 'Conseil' },
        { key: 'source', label: 'Source' },
      ],
      rows: () => service.advices.all(),
      fields: [...adviceFields.slice(0, 5), { ...pollutantField, required: false, emptyLabel: 'Tous',
        get options() {
          return service.pollutants.all().map((p) => ({ value: p.id, label: p.symbole }));
        } }, ...adviceFields.slice(5)],
      create: (value) => service.advices.add(value),
      update: (row, value) => service.advices.update(row['id'], value),
      remove: (row) => service.advices.remove(row['id']),
    },
    {
      key: 'conseils-officiels',
      title: 'Conseils officiels (API)',
      idKey: 'id',
      columns: [
        { key: 'pourQui', label: 'Pour qui', value: (r) => toLabel(r['profil'] ?? r['situation']) },
        { key: 'texte', label: 'Conseil traduit' },
        { key: 'texteOriginal', label: 'Texte d’origine' },
        { key: 'source', label: 'API' },
        { key: 'statut', label: 'Statut', type: 'badge' },
      ],
      rows: () => service.officiels.all(),
      fields: [
        { key: 'texte', label: 'Conseil traduit', type: 'textarea', ...REGLES_PHRASE, maxLength: 400 },
        { key: 'statut', label: 'Statut', type: 'select', required: true, options: enumOptions(StatutConseil), hint: 'Un conseil masqué n’est plus montré.' },
      ],
      update: (row, value) => service.officiels.update(row['id'], value),
      actions: [
        { label: 'Vérifié', show: (r) => r['statut'] === StatutConseil.A_VERIFIER, run: (r) => service.officiels.update(r['id'], { statut: StatutConseil.VERIFIE }) },
        { label: 'Rétablir', show: (r) => r['statut'] === StatutConseil.MASQUE, run: (r) => service.officiels.update(r['id'], { statut: StatutConseil.A_VERIFIER }) },
      ],
      removeLabel: 'Masquer',
      removeShow: (r) => r['statut'] !== StatutConseil.MASQUE,
      remove: (row) => service.officiels.remove(row['id']),
    },
    {
      key: 'alertes',
      title: 'Emails d’alerte',
      idKey: 'id',
      columns: [
        { key: 'dateCreation', label: 'Date', type: 'datetime' },
        { key: 'nomZone', label: 'Zone' },
        { key: 'type', label: 'Message', value: (r) => (r['type'] === 'DEBUT' ? 'Air devenu mauvais' : 'Retour à la normale') },
        { key: 'email', label: 'Destinataire' },
        { key: 'statut', label: 'Statut', type: 'badge' },
        { key: 'tentatives', label: 'Essais' },
        { key: 'erreur', label: 'Erreur' },
      ],
      rows: () => service.alertes(),
      actions: [{ label: 'Renvoyer', show: (r) => r['statut'] === 'ECHEC', run: (r) => service.renvoyerAlerte(r['id']) }],
    },
    {
      key: 'profiles',
      title: 'Profils santé',
      idKey: 'id',
      columns: [
        { key: 'userId', label: 'Utilisateur n°' },
        { key: 'dateMiseAJour', label: 'Mis à jour le', type: 'datetime' },
      ],
      rows: () => service.profiles.all(),
      // Suppression sur demande de l'utilisateur uniquement.
      remove: (row) => service.profiles.remove(row['id']),
    },
    {
      key: 'statistics',
      title: 'Statistiques anonymes',
      idKey: 'profil',
      columns: [
        { key: 'profil', label: 'Profil', value: (r) => toLabel(r['profil']) },
        { key: 'nombrePersonnes', label: 'Nombre de personnes' },
      ],
      rows: () => service.statistics(),
    },
  ];
}
