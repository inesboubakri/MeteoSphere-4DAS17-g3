import { Component } from '@angular/core';
import { Sky } from '../sky/sky';

/** Le paysage de Sidi Bou Saïd à l'heure qu'il est, derrière la connexion et l'inscription. */
@Component({
  selector: 'app-auth-background',
  imports: [Sky],
  templateUrl: './auth-background.html',
  styleUrl: './auth-background.css',
})
export class AuthBackground {}
