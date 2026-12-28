import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Sky } from '../../shared/components/sky/sky';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink, Sky],
  templateUrl: './not-found.html',
  styleUrl: './not-found.css',
})
export class NotFound {}
