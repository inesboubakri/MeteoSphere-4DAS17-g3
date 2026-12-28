import { Component, OnInit, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { AuthBackground } from '../../shared/components/auth-background/auth-background';
import { Icon } from '../../shared/components/icon/icon';

@Component({
  selector: 'app-login',
  imports: [AuthBackground, Icon, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login implements OnInit {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  /** Retour de Keycloak : l'utilisateur est connecté, on ouvre son espace. */
  ngOnInit(): void {
    if (this.auth.isLoggedIn()) {
      this.router.navigateByUrl(this.auth.homeUrl());
    }
  }
}
