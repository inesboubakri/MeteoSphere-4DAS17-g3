import { Component, inject, signal, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { AuthBackground } from '../../shared/components/auth-background/auth-background';

@Component({
  selector: 'app-login',
  imports: [AuthBackground],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly error = signal('');

  ngOnInit(): void {
    if (this.auth.isLoggedIn()) {
      this.router.navigateByUrl(this.auth.homeUrl());
    }
  }

  protected async submit(): Promise<void> {
    try {
      await this.auth.login();
    } catch {
      this.error.set('Impossible de contacter le serveur Keycloak.');
    }
  }
}
