import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, ActivatedRoute, RouterModule } from '@angular/router';
import { MetadataService, ContentTypeResponse, MetadataFieldResponse } from '../../../services/metadata.service';

@Component({
  selector: 'app-content-type-detail',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './content-type-detail.component.html',
  styleUrls: ['./content-type-detail.component.css']
})
export class ContentTypeDetailComponent implements OnInit {
  contentType: ContentTypeResponse | null = null;
  fields: MetadataFieldResponse[] = [];
  loading = true;
  error = '';
  activeTab: 'overview' | 'fields' | 'aspects' = 'overview';

  constructor(
    private metadataService: MetadataService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.params['id'];
    if (id) {
      this.loadContentType(id);
      this.loadFields(id);
    }
  }

  loadContentType(id: number): void {
    this.metadataService.getContentTypeById(id).subscribe({
      next: (response) => {
        this.contentType = response;
        this.loading = false;
      },
      error: (err) => {
        this.error = err.error?.message || 'Erreur lors du chargement';
        this.loading = false;
      }
    });
  }

  loadFields(id: number): void {
    this.metadataService.getFieldsByContentTypeId(id).subscribe({
      next: (fields) => {
        this.fields = fields;
      },
      error: (err) => {
        console.error('Error loading fields:', err);
      }
    });
  }

  setActiveTab(tab: 'overview' | 'fields' | 'aspects'): void {
    this.activeTab = tab;
  }

  goBack(): void {
    this.router.navigate(['/metadata/content-types']);
  }

  goToEdit(): void {
    if (this.contentType) {
      this.router.navigate(['/metadata/content-types/edit', this.contentType.id]);
    }
  }

  getDataTypeIcon(dataType: string): string {
    const icons: Record<string, string> = {
      'STRING': 'Aa',
      'TEXT': 'T',
      'INTEGER': '123',
      'DECIMAL': '1.5',
      'BOOLEAN': '✓',
      'DATE': '📅',
      'DATETIME': '🕐',
      'TIME': '⏰',
      'ENUM': '☰',
      'LIST': '📋',
      'MAP': '🗺',
      'REFERENCE': '🔗'
    };
    return icons[dataType] || '?';
  }

  getUIComponentLabel(uiComponent: string): string {
    const labels: Record<string, string> = {
      'TEXT_INPUT': 'Champ texte',
      'TEXTAREA': 'Zone de texte',
      'NUMBER_INPUT': 'Nombre',
      'DATE_PICKER': 'Date',
      'TIME_PICKER': 'Heure',
      'DATETIME_PICKER': 'Date et heure',
      'SELECT': 'Sélection',
      'MULTI_SELECT': 'Multi-sélection',
      'CHECKBOX': 'Case à cocher',
      'RADIO': 'Bouton radio',
      'TOGGLE': 'Interrupteur',
      'FILE_UPLOAD': 'Téléchargement',
      'RICH_TEXT': 'Texte riche',
      'TAG_INPUT': 'Tags'
    };
    return labels[uiComponent] || uiComponent;
  }
}
