import { AuthService } from '../../../core/auth/auth.service';
import { Row, TableConfig, enumOptions, toLabel } from '../../../shared/models/table-config';
import { NiveauVigilance, StatutSignalement, TypePhenomene } from '../models/report.models';
import { ReportsService } from '../services/reports.service';

export function reportsTables(service: ReportsService, auth: AuthService): TableConfig[] {
  const photos = (report: Row): TableConfig => ({
    key: 'photos',
    title: 'Photos',
    idKey: 'idPhoto',
    columns: [
      { key: 'url', label: 'Fichier' },
      { key: 'dateUpload', label: 'Ajoutée le', type: 'datetime' },
    ],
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
      { key: 'dateVote', label: 'Date', type: 'datetime' },
    ],
    rows: () => service.votes.all().filter((v) => v.idReport === report['idReport']),
    remove: (row) => service.votes.remove(row['idVote']),
  });

  const bulletins = (zone: Row): TableConfig => ({
    key: 'bulletins',
    title: 'Bulletins officiels',
    idKey: 'idBulletin',
    columns: [
      { key: 'titre', label: 'Titre' },
      { key: 'niveau', label: 'Niveau', type: 'badge' },
      { key: 'dateDebut', label: 'Début', type: 'datetime' },
      { key: 'dateFin', label: 'Fin', type: 'datetime' },
    ],
    rows: () => service.bulletins.all().filter((b) => b.idVigilance === zone['idVigilance']),
    fields: [
      { key: 'titre', label: 'Titre', type: 'text', required: true },
      { key: 'message', label: 'Message', type: 'textarea', required: true },
      { key: 'niveau', label: 'Niveau', type: 'select', required: true, options: enumOptions(NiveauVigilance) },
      { key: 'dateDebut', label: 'Début', type: 'datetime-local', required: true },
      { key: 'dateFin', label: 'Fin', type: 'datetime-local', required: true, notBefore: 'dateDebut' },
    ],
    create: (value) => service.bulletins.add({ ...value, idVigilance: zone['idVigilance'], meteorologueId: auth.userId() }),
    update: (row, value) => service.bulletins.update(row['idBulletin'], value),
    remove: (row) => service.bulletins.remove(row['idBulletin']),
  });

  const setStatus = (row: Row, statut: StatutSignalement) => service.reports.update(row['idReport'], { statut });

  return [
    {
      key: 'reports',
      title: 'Signalements',
      idKey: 'idReport',
      columns: [
        { key: 'type', label: 'Phénomène', value: (r) => toLabel(r['type']) },
        { key: 'gravite', label: 'Gravité', type: 'badge' },
        { key: 'zoneId', label: 'Zone' },
        { key: 'statut', label: 'Statut', type: 'badge' },
        { key: 'scoreFiabilite', label: 'Fiabilité' },
        { key: 'dateCreation', label: 'Date', type: 'datetime' },
      ],
      rows: () => service.reports.all(),
      actions: [
        { label: 'Valider', show: (r) => r['statut'] === StatutSignalement.EN_ATTENTE, run: (r) => setStatus(r, StatutSignalement.VALIDE) },
        { label: 'Rejeter', show: (r) => r['statut'] === StatutSignalement.EN_ATTENTE, run: (r) => setStatus(r, StatutSignalement.REJETE) },
      ],
      remove: (row) => service.removeReport(row['idReport']),
      children: (report) => [photos(report), comments(report), votes(report)],
    },
    {
      key: 'vigilance',
      title: 'Zones de vigilance',
      idKey: 'idVigilance',
      columns: [
        { key: 'zoneId', label: 'Zone' },
        { key: 'typeRisque', label: 'Risque', value: (r) => toLabel(r['typeRisque']) },
        { key: 'indice', label: 'Indice' },
        { key: 'niveau', label: 'Niveau', type: 'badge' },
        { key: 'cause', label: 'Cause' },
      ],
      rows: () => service.vigilance.all(),
      fields: [
        { key: 'zoneId', label: 'Zone', type: 'text', required: true },
        { key: 'typeRisque', label: 'Risque', type: 'select', required: true, options: enumOptions(TypePhenomene) },
        { key: 'indice', label: 'Indice (0 à 100)', type: 'number', required: true, min: 0, max: 100 },
        { key: 'niveau', label: 'Niveau', type: 'select', required: true, options: enumOptions(NiveauVigilance) },
        { key: 'cause', label: 'Cause', type: 'text' },
      ],
      create: (value) => service.vigilance.add({ ...value, dateMiseAJour: new Date().toISOString().slice(0, 16) }),
      update: (row, value) =>
        service.vigilance.update(row['idVigilance'], { ...value, dateMiseAJour: new Date().toISOString().slice(0, 16) }),
      remove: (row) => service.removeVigilance(row['idVigilance']),
      children: (zone) => [bulletins(zone)],
    },
    {
      key: 'badges',
      title: 'Badges',
      idKey: 'idBadge',
      columns: [
        { key: 'nom', label: 'Nom' },
        { key: 'userId', label: 'Utilisateur n°' },
        { key: 'description', label: 'Description' },
        { key: 'dateObtention', label: 'Obtenu le', type: 'date' },
      ],
      rows: () => service.badges.all(),
      fields: [
        { key: 'nom', label: 'Nom', type: 'text', required: true },
        { key: 'userId', label: 'Numéro de l’utilisateur', type: 'number', required: true, min: 1 },
        { key: 'description', label: 'Description', type: 'textarea' },
        { key: 'dateObtention', label: 'Date d’obtention', type: 'date', required: true },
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
        { key: 'zoneId', label: 'Zone' },
        { key: 'typeRisque', label: 'Risque', value: (r) => toLabel(r['typeRisque']) },
        { key: 'canal', label: 'Canal', value: (r) => toLabel(r['canal']) },
      ],
      rows: () => service.subscriptions.all(),
      remove: (row) => service.subscriptions.remove(row['idSubscription']),
    },
  ];
}
