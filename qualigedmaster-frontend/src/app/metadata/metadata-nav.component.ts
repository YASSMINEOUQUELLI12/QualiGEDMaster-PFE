import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

@Component({
  selector: 'app-metadata-nav',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  template: `
    <header class="metadata-nav">
      <div>
        <h1 class="metadata-nav__title">Module Métadonnées</h1>
        <p class="metadata-nav__subtitle">Administration des types de contenu, champs et formulaires</p>
      </div>
      <nav class="metadata-nav__links" aria-label="Navigation métadonnées">
        <a routerLink="/metadata/content-types" routerLinkActive="is-active" class="metadata-nav__link">Types de contenu</a>
        <a routerLink="/metadata/fields" routerLinkActive="is-active" class="metadata-nav__link">Champs</a>
        <a routerLink="/metadata/forms" routerLinkActive="is-active" class="metadata-nav__link">Formulaires</a>
        <a routerLink="/admin/models-manager/models-list" class="metadata-nav__link metadata-nav__link--secondary">Models Manager</a>
        <a routerLink="/documents" class="metadata-nav__link metadata-nav__link--secondary">← Documents</a>
      </nav>
    </header>
  `,
  styles: [`
    :host { display: block; position: relative; z-index: 1; }
    .metadata-nav {
      display: flex; flex-wrap: wrap; justify-content: space-between; align-items: flex-start;
      gap: 16px; margin-bottom: 20px; padding: 20px 24px; border-radius: 16px;
      background: rgba(255, 255, 255, 0.94); border: 1px solid rgba(93, 64, 55, 0.12);
      box-shadow: 0 8px 24px rgba(93, 64, 55, 0.08);
    }
    .metadata-nav__title { margin: 0 0 4px; font-size: 1.5rem; color: #3e2723; }
    .metadata-nav__subtitle { margin: 0; color: #6f6760; font-size: 0.9rem; }
    .metadata-nav__links { display: flex; flex-wrap: wrap; gap: 8px; }
    .metadata-nav__link {
      display: inline-flex; align-items: center; padding: 8px 14px; border-radius: 999px;
      text-decoration: none; font-size: 0.875rem; font-weight: 600; color: #5d4037;
      background: rgba(218, 165, 32, 0.12); border: 1px solid rgba(218, 165, 32, 0.28);
    }
    .metadata-nav__link:hover, .metadata-nav__link.is-active {
      background: #daa520; color: #fff; border-color: #daa520;
    }
    .metadata-nav__link--secondary {
      background: rgba(93, 64, 55, 0.06); border-color: rgba(93, 64, 55, 0.14);
    }
  `]
})
export class MetadataNavComponent {}
