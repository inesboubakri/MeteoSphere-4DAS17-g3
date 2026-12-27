import { ZONE_FIELD, zoneName } from '../../../shared/data/zones';
import { Row, TableConfig, enumOptions, toLabel } from '../../../shared/models/table-config';
import { NiveauVigilance, StatutSignalement, TypeBadge } from '../models/report.models';
import { RISK_FIELD } from '../reports.fields';
import { ReportsService } from '../services/reports.service';

export function reportsTables(service: ReportsService): TableConfig[] {
  const photos = (report: Row): TableConfig => ({
    key: 'photos',
    title: 'Photos',
    idKey: 'idPhoto',
    columns: [{ key: 'url', label: 'Fichier' }],
    rows: () => service.photos.all().filter((p) => p.idReport === report['idReport']),
    remove: (row) => service.photos.remove(row['idPhoto']),
  });

  const comments = (report: Row): TableConfig => ({
    key: 'comments',
    title: 'Commentaires',
    idKey: 'idComment',
    columns: [
      { key: 'userId', label: 'Utilisateur n°' },
      { key: 'contenu', label: 'Commentaire' },
      { key: 'dateCreation', label: 'Date', type: 'datetime' },
    ],
    rows: () => service.comments.all().filter((c) => c.idReport === report['idReport']),
    updateLabel: 'Modérer',
    fields: [{ key: 'contenu', label: 'Commentaire', type: 'textarea', required: true }],
    update: (row, value) => service.comments.update(row['idComment'], value),
    remove: (row) => service.comments.remove(row['idComment']),
  });

  const votes = (report: Row): TableConfig => ({
    key: 'votes',
    title: 'Votes',
    idKey: 'idVote',
    columns: [
      { key: 'userId', label: 'Utilisateur n°' },
      { key: 'valeur', label: 'Vote', value: (r) => toLabel(r['valeur']) },
    ],
    rows: () => service.votes.all().filter((v) => v.idReport === report['idReport']),
    remove: (row) => service.votes.remove(row['idVote']),
  });

  /** Tous les bulletins, ou seulement ceux d'une zone de vigilance. */
  const bulletins = (zone?: Row): TableConfig => ({
    key: 'bulletins',
    title: 'Bulletins officiels',
    idKey: 'idBulletin',
    columns: [
      ...(zone ? [] : [
        { key: 'zoneId', label: 'Zone', value: (r: Row) => zoneName(r['zoneId']) },
        { key: 'typeRisque', label: 'Risque', value: (r: Row) => toLabel(r['typeRisque']) },
      ]),
      { key: 'niveau', label: 'Niveau', type: 'badge' },
      { key: 'message', label: 'Message' },
      { key: 'meteorologueId', label: 'Origine', value: (r) => (r['meteorologueId'] ? 'Admin' : 'Automatique') },
      { key: 'dateDebut', label: 'Début', type: 'datetime' },
      { key: 'dateFin', label: 'Fin', type: 'datetime' },
    ],
    rows: () => service.bulletins.all().filter((b) => !zone || (b.zoneId === zone['zoneId'] && b.typeRisque === zone['typeRisque'])),
    createLabel: 'Publier un bulletin',
    fields: [
      ...(zone ? [] : [ZONE_FIELD, RISK_FIELD]),
      { key: 'niveau', label: 'Niveau', type: 'select', required: true, options: enumOptions(NiveauVigilance) },
      { key: 'message', label: 'Message', type: 'textarea', required: true, maxLength: 2000 },
      { key: 'dateDebut', label: 'Début', type: 'datetime-local', required: true },
      { key: 'dateFin', label: 'Fin', type: 'datetime-local', required: true, notBefore: 'dateDebut' },
    ],
    create: (value) => service.bulletins.add({ zoneId: zone?.['zoneId'], typeRisque: zone?.['typeRisque'], ...value }),
    update: (row, value) => service.bulletins.update(row['idBulletin'], value),
    remove: (row) => service.bulletins.remove(row['idBulletin']),
  });

  return [
    {
      key: 'reports',
      title: 'Signalements',
      idKey: 'idReport',
      columns: [
        { key: 'type', label: 'Phénomène', value: (r) => toLabel(r['type']) },
        { key: 'gravite', label: 'Gravité', type: 'badge' },
        { key: 'zoneId', label: 'Zone', value: (r) => zoneName(r['zoneId']) },
        { key: 'statut', label: 'Statut', type: 'badge' },
        { key: 'scoreFiabilite', label: 'Fiabilité' },
        { key: 'dateCreation', label: 'Date', type: 'datetime' },
      ],
      rows: () => service.reports.all(),
      actions: [
        { label: 'Valider', show: (r) => r['statut'] === StatutSignalement.EN_ATTENTE, run: (r) => service.setStatus(r['idReport'], StatutSignalement.VALIDE) },
        { label: 'Rejeter', show: (r) => r['statut'] === StatutSignalement.EN_ATTENTE, run: (r) => service.setStatus(r['idReport'], StatutSignalement.REJETE) },
      ],
      remove: (row) => service.reports.remove(row['idReport']),
      children: (report) => {
        service.open(report['idReport']);
        return [photos(report), comments(report), votes(report)];
      },
    },
    {
      key: 'vigilance',
      title: 'Zones de vigilance',
      idKey: 'idVigilance',
      columns: [
        { key: 'zoneId', label: 'Zone', value: (r) => zoneName(r['zoneId']) },
        { key: 'typeRisque', label: 'Risque', value: (r) => toLabel(r['typeRisque']) },
        { key: 'indice', label: 'Indice' },
        { key: 'niveau', label: 'Niveau', type: 'badge' },
        { key: 'cause', label: 'Cause' },
      ],
      rows: () => service.vigilance.all(),
      fields: [
        ZONE_FIELD,
        RISK_FIELD,
        { key: 'indice', label: 'Indice (0 à 100)', type: 'number', required: true, min: 0, max: 100, integer: true,
          hint: 'Jaune à partir de 40, orange à partir de 60, rouge à partir de 80.' },
        { key: 'cause', label: 'Cause', type: 'text', maxLength: 500 },
      ],
      create: (value) => service.vigilance.add(value),
      update: (row, value) => service.vigilance.update(row['idVigilance'], value),
      remove: (row) => service.vigilance.remove(row['idVigilance']),
      children: (zone) => [bulletins(zone)],
    },
    bulletins(),
    {
      key: 'badges',
      title: 'Badges',
      idKey: 'idBadge',
      columns: [
        { key: 'type', label: 'Badge', value: (r) => toLabel(r['type']) },
        { key: 'userId', label: 'Utilisateur n°' },
        { key: 'dateObtention', label: 'Obtenu le', type: 'date' },
      ],
      rows: () => service.badges.all(),
      fields: [
        { key: 'type', label: 'Badge', type: 'select', required: true, options: enumOptions(TypeBadge) },
        { key: 'userId', label: 'Numéro de l’utilisateur', type: 'number', required: true, min: 1 },
      ],
      create: (value) => service.badges.add(value),
      update: (row, value) => service.badges.update(row['idBadge'], value),
      remove: (row) => service.badges.remove(row['idBadge']),
    },
    {
      key: 'subscriptions',
      title: 'Abonnements',
      idKey: 'idSubscription',
      columns: [
        { key: 'userId', label: 'Utilisateur n°' },
        { key: 'zoneId', label: 'Zone', value: (r) => zoneName(r['zoneId']) },
        { key: 'typeRisque', label: 'Risque', value: (r) => toLabel(r['typeRisque'] ?? 'TOUS') },
      ],
      rows: () => service.subscriptions.all(),
      remove: (row) => service.subscriptions.remove(row['idSubscription']),
    },
  ];
}
