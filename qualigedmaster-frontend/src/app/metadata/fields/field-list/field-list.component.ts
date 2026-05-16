import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { MetadataService, MetadataFieldResponse, ContentTypeResponse } from '../../../services/metadata.service';

@Component({
  selector: 'app-field-list',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule],
  templateUrl: './field-list.component.html',
  styleUrls: ['./field-list.component.css']
})
export class FieldListComponent implements OnInit {
  fields: MetadataFieldResponse[] = [];
  contentTypes: ContentTypeResponse[] = [];
  loading = false;
  error = '';
  successMessage = '';

  // Filters
  selectedContentTypeId: number | null = null;
  searchTerm = '';
  filteredFields: MetadataFieldResponse[] = [];

  // Delete confirmation
  deleteId: number | null = null;

  constructor(
    private metadataService: MetadataService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.loadContentTypes();
    this.loadFields();
  }

  loadContentTypes(): void {
    this.metadataService.getAllContentTypes(0, 100).subscribe({
      next: (response) => {
        this.contentTypes = response.content;
      },
      error: (err) => {
        console.error('Error loading content types:', err);
      }
    });
  }

  loadFields(): void {
    this.loading = true;
    this.error = '';
    if (this.selectedContentTypeId) {
      this.metadataService.getFieldsByContentTypeId(this.selectedContentTypeId).subscribe({
        next: (fields) => {
          this.fields = fields;
          this.applyFilters();
          this.loading = false;
        },
        error: (err) => {
          this.error = err.error?.message || 'Erreur lors du chargement des champs';
          this.loading = false;
        }
      });
    } else {
      // Load fields from all content types
      this.fields = [];
      this.loading = false;
      this.applyFilters();
    }
  }

  loadFieldsByContentType(contentType: ContentTypeResponse): void {
    this.selectedContentTypeId = contentType.id;
    this.loadFields();
  }

  applyFilters(): void {
    let result = [...this.fields];
    
    if (this.searchTerm.trim()) {
      const term = this.searchTerm.toLowerCase();
      result = result.filter(field =>
        field.fieldName.toLowerCase().includes(term) ||
        field.label.toLowerCase().includes(term) ||
        (field.helpText && field.helpText.toLowerCase().includes(term))
      );
    }
    
    this.filteredFields = result;
  }

  search(): void {
    this.applyFilters();
  }

  filterByContentType(): void {
    this.loadFields();
  }

  clearFilter(): void {
    this.selectedContentTypeId = null;
    this.searchTerm = '';
    this.loadFields();
  }

  confirmDelete(id: number): void {
    this.deleteId = id;
  }

  cancelDelete(): void {
    this.deleteId = null;
  }

  deleteField(): void {
    if (!this.deleteId) return;
    
    this.loading = true;
    this.metadataService.deleteField(this.deleteId).subscribe({
      next: () => {
        this.successMessage = 'Champ supprimé avec succès';
        this.deleteId = null;
        this.loadFields();
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (err) => {
        this.error = err.error?.message || 'Erreur lors de la suppression';
        this.loading = false;
        this.deleteId = null;
      }
    });
  }

  goToCreate(): void {
    if (this.selectedContentTypeId) {
      this.router.navigate(['/metadata/fields/new'], { 
        queryParams: { contentTypeId: this.selectedContentTypeId } 
      });
    } else {
      this.router.navigate(['/metadata/fields/new']);
    }
  }

  goToEdit(id: number): void {
    this.router.navigate(['/metadata/fields/edit', id]);
  }

  getContentTypeName(contentTypeId?: number): string {
    if (!contentTypeId) return '-';
    const ct = this.contentTypes.find(c => c.id === contentTypeId);
    return ct ? ct.displayName : '-';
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
