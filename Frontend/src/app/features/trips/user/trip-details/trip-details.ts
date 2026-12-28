import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../../core/auth/auth.service';
import { ConfirmDialog } from '../../../../shared/components/confirm-dialog/confirm-dialog';
import { FormModal } from '../../../../shared/components/form-modal/form-modal';
import { Icon } from '../../../../shared/components/icon/icon';
import { PageHeader } from '../../../../shared/components/page-header/page-header';
import { FieldConfig, FormRequest, enumOptions } from '../../../../shared/models/table-config';
import { Shelter } from '../../../refuges/models/refuge.models';
import { CategorieObjet, PackingItem, StatutActivite, TripActivity, TripEvaluation, TripStop, TypeActivite } from '../../models/trip.models';
import { LabelPipe } from '../../../../shared/pipes/label.pipe';
import { TripsService } from '../../services/trips.service';
import { Landscape } from '../landscape/landscape';

@Component({
  selector: 'app-trip-details',
  imports: [ConfirmDialog, DatePipe, FormModal, Icon, LabelPipe, Landscape, PageHeader, RouterLink],
  templateUrl: './trip-details.html',
  styleUrl: './trip-details.css',
})
export class TripDetails {
  protected readonly service = inject(TripsService);
  private readonly auth = inject(AuthService);

  readonly id = input<string>();

  protected readonly form = signal<FormRequest | null>(null);
  /** Suppression en attente de confirmation. */
  protected readonly pendingDelete = signal<(() => void) | null>(null);

  protected readonly evaluation = signal<TripEvaluation | null>(null);
  protected readonly shelters = signal<Shelter[] | null>(null);

  protected readonly trip = computed(() => {
    const trip = this.service.trips.find(this.id());
    return trip?.userId === this.auth.userId() ? trip : undefined;
  });
  protected readonly stops = computed(() => {
    const trip = this.trip();
    return trip
      ? this.service.stopsOf(trip.idTrip).map((stop) => ({ stop, activities: this.service.activitiesOf(stop.idStop) }))
      : [];
  });
  protected readonly packing = computed(() => (this.trip() ? this.service.packingOf(this.trip()!.idTrip) : []));
  protected readonly packed = computed(() => this.packing().filter((item) => item.coche).length);

  protected isOutdoor(idActivity: string): boolean {
    return this.service.activities.find(idActivity)?.type === TypeActivite.EXTERIEUR;
  }

  protected evaluate(): void {
    this.service.evaluate(this.trip()!.idTrip)
      .subscribe({ next: (result) => this.evaluation.set(result), error: () => this.evaluation.set(null) });
  }

  protected findShelters(): void {
    this.service.nearbyShelters(this.trip()!.idTrip)
      .subscribe({ next: (list) => this.shelters.set(list), error: () => this.shelters.set(null) });
  }

  protected editStop(stop?: TripStop): void {
    const fields: FieldConfig[] = [
      { key: 'idDestination', label: 'Destination', type: 'select', required: true,
        options: this.service.destinations.all().map((d) => ({ value: d.idDestination, label: d.nom })) },
      { key: 'arrivee', label: 'Arrivée', type: 'date', required: true },
      { key: 'depart', label: 'Départ', type: 'date', required: true, notBefore: 'arrivee' },
      { key: 'ordre', label: 'Ordre', type: 'number', required: true, min: 1 },
    ];
    this.form.set({
      title: stop ? 'Modifier l’étape' : 'Ajouter une étape',
      fields,
      value: stop,
      save: (value) =>
        stop
          ? this.service.stops.update(stop.idStop, value)
          : this.service.stops.add({ ...value, idTrip: this.trip()!.idTrip }),
    });
  }

  protected editActivity(idStop: string, activity?: TripActivity): void {
    const options = this.service.activities.all().map((a) => ({ value: a.idActivity, label: a.nom }));
    this.form.set({
      title: activity ? 'Modifier l’activité' : 'Ajouter une activité',
      fields: [
        { key: 'idActivity', label: 'Activité', type: 'select', required: true, options },
        { key: 'jour', label: 'Jour', type: 'date', required: true },
        { key: 'heure', label: 'Heure', type: 'time', required: true },
        { key: 'statut', label: 'Statut', type: 'select', required: true, options: enumOptions(StatutActivite) },
        { key: 'alternativePluieId', label: 'Plan B en cas de pluie', type: 'select', options },
      ],
      value: activity ?? { statut: StatutActivite.PLANIFIEE },
      save: (value) =>
        activity
          ? this.service.tripActivities.update(activity.idTripActivity, value)
          : this.service.tripActivities.add({ ...value, idStop }),
    });
  }

  protected editItem(item?: PackingItem): void {
    this.form.set({
      title: item ? 'Modifier l’objet' : 'Ajouter à la valise',
      fields: [
        { key: 'objet', label: 'Objet', type: 'text', required: true },
        { key: 'categorie', label: 'Catégorie', type: 'select', required: true, options: enumOptions(CategorieObjet) },
        { key: 'raisonMeteo', label: 'Raison météo', type: 'text' },
        { key: 'coche', label: 'Déjà dans la valise', type: 'checkbox' },
      ],
      value: item,
      save: (value) =>
        item
          ? this.service.packingItems.update(item.idItem, value)
          : this.service.packingItems.add({ ...value, idTrip: this.trip()!.idTrip }),
    });
  }

  protected toggleItem(item: PackingItem): void {
    this.service.packingItems.update(item.idItem, { coche: !item.coche });
  }

  protected askDelete(action: () => void): void {
    this.pendingDelete.set(action);
  }

  protected confirmDelete(): void {
    this.pendingDelete()?.();
    this.pendingDelete.set(null);
  }
}
