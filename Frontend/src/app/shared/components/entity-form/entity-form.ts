import { Component, OnInit, input, output } from '@angular/core';
import { AbstractControl, FormControl, FormGroup, ReactiveFormsModule, ValidationErrors, ValidatorFn, Validators } from '@angular/forms';
import { FieldConfig, Row } from '../../models/table-config';

/** Formulaire réactif construit à partir d'une liste de champs. */
@Component({
  selector: 'app-entity-form',
  imports: [ReactiveFormsModule],
  templateUrl: './entity-form.html',
  styleUrl: './entity-form.css',
})
export class EntityForm implements OnInit {
  readonly fields = input.required<FieldConfig[]>();
  readonly value = input<Row | undefined>(undefined);
  readonly saved = output<Row>();
  readonly cancelled = output<void>();

  protected form = new FormGroup<Record<string, FormControl>>({});

  ngOnInit(): void {
    for (const field of this.fields()) {
      const initial = this.value()?.[field.key] ?? (field.type === 'checkbox' ? false : null);
      this.form.addControl(field.key, new FormControl(initial, this.validators(field)));
    }
    // Une date de fin dépend de la date de début : on revérifie quand un champ change.
    for (const field of this.fields()) {
      if (field.notBefore) {
        this.form.get(field.notBefore)?.valueChanges.subscribe(() => this.form.get(field.key)?.updateValueAndValidity());
      }
    }
  }

  protected errorFor(field: FieldConfig): string {
    const control = this.form.get(field.key);
    if (!control || !control.touched || !control.errors) {
      return '';
    }
    if (control.errors['required']) return 'Ce champ est obligatoire.';
    if (control.errors['min']) return `La valeur minimale est ${field.min}.`;
    if (control.errors['max']) return `La valeur maximale est ${field.max}.`;
    if (control.errors['notBefore']) return 'La date ne peut pas précéder la date de début.';
    return 'Valeur invalide.';
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saved.emit(this.form.getRawValue());
  }

  private validators(field: FieldConfig): ValidatorFn[] {
    const list: ValidatorFn[] = [];
    if (field.required) list.push(Validators.required);
    if (field.min !== undefined) list.push(Validators.min(field.min));
    if (field.max !== undefined) list.push(Validators.max(field.max));
    if (field.notBefore) {
      list.push((control: AbstractControl): ValidationErrors | null => {
        const start = control.parent?.get(field.notBefore!)?.value;
        return start && control.value && control.value < start ? { notBefore: true } : null;
      });
    }
    return list;
  }
}
