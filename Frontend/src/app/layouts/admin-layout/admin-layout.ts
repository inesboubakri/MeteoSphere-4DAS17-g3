import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { ADMIN_MENU } from '../../core/navigation/menu.config';
import { Icon } from '../../shared/components/icon/icon';
import { Navbar } from '../../shared/components/navbar/navbar';
import { Sidebar } from '../../shared/components/sidebar/sidebar';

@Component({
  selector: 'app-admin-layout',
  imports: [Icon, Navbar, Sidebar, RouterLink, RouterOutlet],
  templateUrl: './admin-layout.html',
  styleUrl: './admin-layout.css',
})
export class AdminLayout {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly menu = ADMIN_MENU;
  protected readonly menuOpen = signal(false);

  protected logout(): void {
    this.auth.logout();
    this.router.navigateByUrl('/connexion');
  }
}
