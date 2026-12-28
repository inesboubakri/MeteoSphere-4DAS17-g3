import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { USER_MENU } from '../../core/navigation/menu.config';
import { Icon } from '../../shared/components/icon/icon';
import { Navbar } from '../../shared/components/navbar/navbar';
import { Sidebar } from '../../shared/components/sidebar/sidebar';

@Component({
  selector: 'app-user-layout',
  imports: [Icon, Navbar, Sidebar, RouterLink, RouterOutlet],
  templateUrl: './user-layout.html',
  styleUrl: './user-layout.css',
})
export class UserLayout {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly menu = USER_MENU;
  protected readonly menuOpen = signal(false);

  protected logout(): void {
    this.auth.logout();
    this.router.navigateByUrl('/connexion');
  }
}
