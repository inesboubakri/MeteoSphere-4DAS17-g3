import { Component, computed, inject } from '@angular/core';
import { AuthService } from '../../core/auth/auth.service';
import { Icon } from '../../shared/components/icon/icon';
import { PageHeader } from '../../shared/components/page-header/page-header';

@Component({
  selector: 'app-profile',
  imports: [Icon, PageHeader],
  templateUrl: './profile.html',
  styleUrl: './profile.css',
})
export class Profile {
  protected readonly auth = inject(AuthService);
  protected readonly initials = computed(() => (this.auth.currentUser()?.nom ?? '').split(' ').map((word) => word[0]).join('').slice(0, 2).toUpperCase());
}
