import { Row, TableConfig } from '../../shared/models/table-config';
import { AirService } from './services/air.service';

/** Relation ManyToMany : polluants d'une source ou d'un profil santé, avec Affecter et Désaffecter. */
export function linkedPollutants(
  service: AirService,
  ressource: 'pollution-sources' | 'sensitivity-caches',
  owner: Row,
  title: string,
): TableConfig {
  const id: number = owner['id'];
  const linked: number[] = owner['pollutantIds'] ?? [];
  return {
    key: `polluants-${ressource}`,
    title,
    idKey: 'id',
    columns: [
      { key: 'symbole', label: 'Symbole' },
      { key: 'nom', label: 'Nom' },
      { key: 'seuilAlerte', label: 'Seuil d’alerte', value: (p) => `${p['seuilAlerte']} ${p['unite']}` },
    ],
    rows: () => service.pollutants.all().filter((p) => linked.includes(p.id)),
    fields: [
      {
        key: 'pollutantId', label: 'Polluant', type: 'select', required: true,
        get options() {
          return service.pollutants.all().filter((p) => !linked.includes(p.id)).map((p) => ({ value: p.id, label: `${p.symbole} — ${p.nom}` }));
        },
      },
    ],
    createLabel: 'Affecter un polluant',
    create: (value) => service.affecterPolluant(ressource, id, value['pollutantId']),
    removeLabel: 'Désaffecter',
    remove: (pollutant) => service.desaffecterPolluant(ressource, id, pollutant['id']),
  };
}
