import { Component } from '@angular/core';

import { CommonModule } from '@angular/common';

import { RouterOutlet, RouterLink, RouterLinkActive } from '@angular/router';
import { ButtonModule } from 'primeng/button';

@Component({

  selector: 'app-models-manager-shell',

  standalone: true,

  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive, ButtonModule],

  templateUrl: './models-manager-shell.component.html',

  styleUrl: './models-manager-shell.component.css'

})

export class ModelsManagerShellComponent {

  readonly navSections: { title: string; links: { path: string; label: string }[] }[] = [

    {

      title: '1. Modèles documentaires',

      links: [

        { path: 'models-list', label: 'Liste des modèles' },

        { path: 'model-create', label: 'Créer un modèle' }

      ]

    },

    {

      title: '2. Types',

      links: [

        { path: 'type-list', label: 'Types de documents' },

        { path: 'type-create', label: 'Créer un type' }

      ]

    },

    {

      title: '3–5. Propriétés & aspects',

      links: [

        { path: 'property-list', label: 'Propriétés' },

        { path: 'property-create', label: 'Nouvelle propriété' },

        { path: 'aspect-list', label: 'Aspects' },

        { path: 'aspect-create', label: 'Nouvel aspect' },

        { path: 'constraint-list', label: 'Contraintes' }

      ]

    },

    {

      title: '6–7. Formulaires & associations',

      links: [

        { path: 'form-designer', label: 'Form designer (JSON)' },

        { path: 'association-manager', label: 'Associations' }

      ]

    }

  ];

}

