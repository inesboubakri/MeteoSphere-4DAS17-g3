import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { PUBLIC_MENU } from '../../core/navigation/menu.config';
import { Footer } from '../../shared/components/footer/footer';
import { Navbar } from '../../shared/components/navbar/navbar';

@Component({
  selector: 'app-public-layout',
  imports: [Footer, Navbar, RouterOutlet],
  templateUrl: './public-layout.html',
  styleUrl: './public-layout.css',
})
export class PublicLayout {
  protected readonly menu = PUBLIC_MENU;
}
