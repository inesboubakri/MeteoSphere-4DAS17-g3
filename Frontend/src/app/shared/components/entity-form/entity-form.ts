import { Component, OnInit, effect, input, output, signal, untracked } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { FormErrors } from '../../data/submission';
import { fieldError } from '../../models/field-rules';
import { FieldConfig, Row } from '../../models/table-config';

/** Formulaire réactif construit à partir d'une liste de champs. Un champ touché montre son erreur tout de suite. */
@Component({
  selector: 'app-entity-form',
  imports: [ReactiveFormsModule],
  templateUrl: './entity-form.html',
  styleUrl: './entity-form.css',
})
export class EntityForm implements OnInit {
  readonly fields = input.required<FieldConfig[]>();
  readonly value = input<Row | undefined>(undefined);
  /** Refus du backend, montrés jusqu'à la prochaine modification. */
  readonly errors = input<FormErrors>({});
  readonly saving = input(false);
  readonly saved = output<Row>();
  readonly cancelled = output<void>();

  protected form = new FormGroup<Record<string, FormControl>>({});
  protected readonly refused = signal<FormErrors>({});

  constructor() {
    effect(() => {
      const errors = this.errors();
      untracked(() => {
        this.refused.set(errors);
        Object.keys(errors).forEach((key) => this.form.get(key)?.markAsTouched());
      });
    });
  }

  ngOnInit(): void {
    for (const field of this.fields()) {
      const empty = field.type === 'checkbox' ? false : field.type === 'checklist' ? [] : null;
      this.form.addControl(field.key, new FormControl(this.value()?.[field.key] ?? empty, () => this.validate(field)));
    }
    this.revalidate();
    // Une règle peut dépendre d'un autre champ : on revérifie tout à chaque changement.
    this.form.valueChanges.subscribe(() => {
      this.refused.set({});
      this.revalidate();
    });
  }

  private validate(field: FieldConfig): { message: string } | null {
    const message = fieldError(field, this.form.get(field.key)?.value, this.form.getRawValue(), this.value());
    return message ? { message } : null;
  }

  private revalidate(): void {
    Object.values(this.form.controls).forEach((control) => control.updateValueAndValidity({ emitEvent: false }));
  }

  protected touch(key: string): void {
    this.form.get(key)?.markAsTouched();
  }

  protected errorFor(field: FieldConfig): string {
    const control = this.form.get(field.key);
    return control?.touched ? control.errors?.['message'] ?? this.refused()[field.key] ?? '' : '';
  }

  protected isValid(field: FieldConfig): boolean {
    const control = this.form.get(field.key);
    const value = control?.value;
    return !!control?.touched && !this.errorFor(field) && value !== null && value !== '' && field.type !== 'checklist' && field.type !== 'checkbox';
  }

  /** Refus qui ne concernent aucun champ affiché. */
  protected otherErrors(): string {
    const keys = this.fields().map((field) => field.key);
    return Object.entries(this.refused()).filter(([key]) => !keys.includes(key)).map(([, message]) => message).join(' · ');
  }

  protected toggle(key: string, value: unknown, checked: boolean): void {
    const control = this.form.get(key)!;
    const others = (control.value as unknown[]).filter((v) => v !== value);
    control.setValue(checked ? [...others, value] : others);
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value: Row = this.form.getRawValue();
    for (const [key, v] of Object.entries(value)) {
      if (typeof v === 'string') value[key] = v.trim() || null;
    }
    this.saved.emit(value);
  }
}
