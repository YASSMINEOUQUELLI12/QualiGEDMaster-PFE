import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-welcome',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './welcome.component.html',
  styleUrls: ['./welcome.component.css']
})
export class WelcomeComponent {
  features = [
    'Stockage sécurisé et confidentiel',
    'Gestion avancée des droits d\'accès',
    'Recherche rapide et intuitive',
    'Accès depuis n\'importe quel appareil'
  ];
}
