import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { AuthBackground } from '../../shared/components/auth-background/auth-background';

@Component({
  selector: 'app-register',
  imports: [AuthBackground, RouterLink],
  templateUrl: './register.html',
  styleUrl: './register.css',
})
export class Register {
  private readonly auth = inject(AuthService);

  protected readonly error = signal('');

  protected async submit(): Promise<void> {
    try {
      await this.auth.register();
    } catch {
      this.error.set("Impossible de contacter le serveur Keycloak.");
    }
  }
}
