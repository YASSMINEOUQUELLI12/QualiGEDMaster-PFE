import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-metadata-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './metadata-shell.component.html',
  styleUrl: './metadata-shell.component.css'
})
export class MetadataShellComponent {}
