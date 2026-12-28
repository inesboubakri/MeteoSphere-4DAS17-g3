import { Row, TableConfig, enumOptions, toLabel } from '../../../shared/models/table-config';
import { CategorieStock, StatutAide, StatutMission } from '../models/refuge.models';
import { ZONE_FIELD, zoneName } from '../../../shared/data/zones';
import { RefugesService } from '../services/refuges.service';

export function refugesTables(service: RefugesService): TableConfig[] {
  const supplies = (shelter: Row): TableConfig => ({
    key: 'supplies',
    title: 'Stocks',
    idKey: 'idSupply',
    columns: [
      { key: 'nom', label: 'Nom' },
      { key: 'categorie', label: 'Catégorie', value: (r) => toLabel(r['categorie']) },
      { key: 'quantite', label: 'Quantité' },
      { key: 'unite', label: 'Unité' },
    ],
    rows: () => service.supplies.all().filter((s) => s.idShelter === shelter['idShelter']),
    fields: [
      { key: 'nom', label: 'Nom', type: 'text', required: true },
      { key: 'categorie', label: 'Catégorie', type: 'select', required: true, options: enumOptions(CategorieStock) },
      { key: 'quantite', label: 'Quantité', type: 'number', required: true, min: 0 },
      { key: 'unite', label: 'Unité', type: 'text', required: true },
    ],
    create: (value) => service.supplies.add({ ...value, idShelter: shelter['idShelter'] }),
    update: (row, value) => service.supplies.update(row['idSupply'], value),
    remove: (row) => service.supplies.remove(row['idSupply']),
  });

  /** Missions vues depuis une demande (on choisit le volontaire) ou depuis un volontaire (on choisit la demande). */
  const missions = (parent: Row, from: 'request' | 'volunteer'): TableConfig => ({
    key: 'missions',
    title: 'Missions',
    idKey: 'idMission',
    columns: [
      from === 'request'
        ? { key: 'idVolunteer', label: 'Volontaire', value: (r) => service.volunteerLabel(r['idVolunteer']) }
        : { key: 'idRequest', label: 'Demande', value: (r) => service.requestLabel(r['idRequest']) },
      { key: 'statut', label: 'Statut', type: 'badge' },
      { key: 'dateAffectation', label: 'Affectée le', type: 'datetime' },
      { key: 'dateFin', label: 'Terminée le', type: 'datetime' },
    ],
    rows: () =>
      service.missions.all().filter((m) =>
        from === 'request' ? m.idRequest === parent['idRequest'] : m.idVolunteer === parent['idVolunteer']),
    fields: [
      from === 'request'
        ? { key: 'idVolunteer', label: 'Volontaire validé', type: 'select', required: true,
            options: service.volunteers.all().filter((v) => v.valide && v.disponible)
              .map((v) => ({ value: v.idVolunteer, label: service.volunteerLabel(v.idVolunteer) })) }
        : { key: 'idRequest', label: 'Demande', type: 'select', required: true,
            options: service.requests.all().filter((r) => r.statut === StatutAide.EN_ATTENTE || r.statut === StatutAide.AFFECTEE)
              .map((r) => ({ value: r.idRequest, label: service.requestLabel(r.idRequest) })) },
    ],
    create: (value) =>
      service.missions.add({ idRequest: parent['idRequest'], idVolunteer: parent['idVolunteer'], ...value }),
    actions: [
      {
        label: 'Annuler',
        show: (r) => r['statut'] === StatutMission.PROPOSEE || r['statut'] === StatutMission.ACCEPTEE,
        run: (r) => service.missions.update(r['idMission'], { statut: StatutMission.ANNULEE }),
      },
    ],
    remove: (row) => service.missions.remove(row['idMission']),
  });

  return [
    {
      key: 'shelters',
      title: 'Abris',
      idKey: 'idShelter',
      columns: [
        { key: 'nom', label: 'Nom' },
        { key: 'zoneId', label: 'Zone', value: (r) => zoneName(r['zoneId']) },
        { key: 'capacite', label: 'Capacité' },
        { key: 'placesLibres', label: 'Places libres' },
        { key: 'ouvert', label: 'Ouvert', type: 'bool' },
      ],
      rows: () => service.shelters.all(),
      fields: [
        { key: 'nom', label: 'Nom', type: 'text', required: true },
        ZONE_FIELD,
        { key: 'latitude', label: 'Latitude', type: 'number', required: true, min: -90, max: 90 },
        { key: 'longitude', label: 'Longitude', type: 'number', required: true, min: -180, max: 180 },
        { key: 'capacite', label: 'Capacité', type: 'number', required: true, min: 0 },
        { key: 'placesLibres', label: 'Places libres', type: 'number', required: true, min: 0 },
        { key: 'ouvert', label: 'Ouvert', type: 'checkbox' },
      ],
      create: (value) => service.shelters.add(value),
      update: (row, value) => service.shelters.update(row['idShelter'], value),
      remove: (row) => service.shelters.remove(row['idShelter']),
      children: (shelter) => [supplies(shelter)],
    },
    {
      key: 'requests',
      title: 'Demandes d’aide',
      idKey: 'idRequest',
      columns: [
        { key: 'typeAide', label: 'Type', value: (r) => toLabel(r['typeAide']) },
        { key: 'urgence', label: 'Urgence', type: 'badge' },
        { key: 'zoneId', label: 'Zone', value: (r) => zoneName(r['zoneId']) },
        { key: 'statut', label: 'Statut', type: 'badge' },
        { key: 'idShelter', label: 'Abri', value: (r) => service.shelterName(r['idShelter']) },
        { key: 'dateCreation', label: 'Créée le', type: 'datetime' },
      ],
      rows: () => service.requests.all(),
      // La seule modification permise à l'admin : affecter un abri.
      updateLabel: 'Affecter un abri',
      fields: [
        { key: 'idShelter', label: 'Abri ouvert', type: 'select', required: true,
          options: service.shelters.all().filter((s) => s.ouvert && s.placesLibres > 0).map((s) => ({ value: s.idShelter, label: s.nom })) },
      ],
      update: (row, value) => service.requests.update(row['idRequest'], { ...value, statut: StatutAide.AFFECTEE }),
      actions: [
        {
          label: 'Clôturer',
          show: (r) => r['statut'] === StatutAide.EN_ATTENTE || r['statut'] === StatutAide.AFFECTEE,
          run: (r) => service.requests.update(r['idRequest'], { statut: StatutAide.RESOLUE }),
        },
      ],
      remove: (row) => service.requests.remove(row['idRequest']),
      children: (request) => [missions(request, 'request')],
    },
    {
      key: 'volunteers',
      title: 'Volontaires',
      idKey: 'idVolunteer',
      columns: [
        { key: 'userId', label: 'Utilisateur n°' },
        { key: 'zoneId', label: 'Zone', value: (r) => zoneName(r['zoneId']) },
        { key: 'competences', label: 'Compétences' },
        { key: 'vehicule', label: 'Véhicule', type: 'bool' },
        { key: 'disponible', label: 'Disponible', type: 'bool' },
        { key: 'valide', label: 'Validé', type: 'bool' },
      ],
      rows: () => service.volunteers.all(),
      fields: [
        ZONE_FIELD,
        { key: 'competences', label: 'Compétences', type: 'text', required: true },
        { key: 'vehicule', label: 'Possède un véhicule', type: 'checkbox' },
        { key: 'disponible', label: 'Disponible', type: 'checkbox' },
      ],
      update: (row, value) => service.volunteers.update(row['idVolunteer'], value),
      actions: [
        { label: 'Valider', show: (r) => !r['valide'], run: (r) => service.volunteers.update(r['idVolunteer'], { valide: true }) },
      ],
      remove: (row) => service.volunteers.remove(row['idVolunteer']),
      children: (volunteer) => [missions(volunteer, 'volunteer')],
    },
  ];
}
