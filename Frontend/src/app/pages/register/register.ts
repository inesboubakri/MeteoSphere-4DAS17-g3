import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthBackground } from '../../shared/components/auth-background/auth-background';

@Component({
  selector: 'app-register',
  imports: [AuthBackground, RouterLink],
  templateUrl: './register.html',
  styleUrl: './register.css',
})
export class Register {}
