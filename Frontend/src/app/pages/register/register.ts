import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { AuthBackground } from '../../shared/components/auth-background/auth-background';
import { Icon } from '../../shared/components/icon/icon';

@Component({
  selector: 'app-register',
  imports: [AuthBackground, Icon, RouterLink],
  templateUrl: './register.html',
  styleUrl: './register.css',
})
export class Register {
  protected readonly auth = inject(AuthService);
}
