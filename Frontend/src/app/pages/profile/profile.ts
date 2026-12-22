import { Component, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth/auth.service';
import { PageHeader } from '../../shared/components/page-header/page-header';

@Component({
  selector: 'app-profile',
  imports: [PageHeader, ReactiveFormsModule],
  templateUrl: './profile.html',
  styleUrl: './profile.css',
})
export class Profile {
  protected readonly auth = inject(AuthService);
  protected readonly saved = signal(false);
  protected readonly nom = new FormControl(this.auth.currentUser()?.nom ?? '', {
    nonNullable: true,
    validators: [Validators.required, Validators.minLength(2)],
  });

  protected save(): void {
    if (this.nom.invalid) {
      this.nom.markAsTouched();
      return;
    }
    this.auth.updateName(this.nom.value);
    this.saved.set(true);
  }
}
