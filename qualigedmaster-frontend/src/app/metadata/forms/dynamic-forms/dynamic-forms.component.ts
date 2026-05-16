import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MetadataService, DynamicFormResponse, ContentTypeResponse } from '../../../services/metadata.service';

@Component({
  selector: 'app-dynamic-forms',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './dynamic-forms.component.html',
  styleUrls: ['./dynamic-forms.component.css']
})
export class DynamicFormsComponent implements OnInit {
  contentTypes: ContentTypeResponse[] = [];
  selectedContentTypeName = '';
  loading = false;
  error = '';
  successMessage = '';

  // Dynamic form data
  dynamicForm: DynamicFormResponse | null = null;
  formData: Record<string, any> = {};
  
  // Preview mode
  previewMode = false;

  constructor(
    private metadataService: MetadataService
  ) {}

  ngOnInit(): void {
    this.loadContentTypes();
  }

  loadContentTypes(): void {
    this.metadataService.getAllContentTypes(0, 100).subscribe({
      next: (response) => {
        this.contentTypes = response.content;
      },
      error: (err) => {
        this.error = 'Erreur lors du chargement des types de contenu';
        console.error('Error:', err);
      }
    });
  }

  loadDynamicForm(): void {
    if (!this.selectedContentTypeName) {
      this.error = 'Veuillez sélectionner un type de contenu';
      return;
    }

    this.loading = true;
    this.error = '';
    this.dynamicForm = null;
    this.formData = {};

    this.metadataService.getDynamicForm(this.selectedContentTypeName).subscribe({
      next: (response) => {
        this.dynamicForm = response;
        // Initialize form data
        if (response.fields) {
          response.fields.forEach(field => {
            if (field.defaultValue) {
              this.formData[field.fieldName] = field.defaultValue;
            } else if (field.dataType === 'BOOLEAN') {
              this.formData[field.fieldName] = false;
            } else {
              this.formData[field.fieldName] = '';
            }
          });
        }
        this.loading = false;
      },
      error: (err) => {
        this.error = err.error?.message || 'Erreur lors du chargement du formulaire';
        this.loading = false;
      }
    });
  }

  loadDynamicFormWithAspects(): void {
    if (!this.selectedContentTypeName) {
      this.error = 'Veuillez sélectionner un type de contenu';
      return;
    }

    this.loading = true;
    this.error = '';
    this.dynamicForm = null;
    this.formData = {};

    this.metadataService.getDynamicFormWithAspects(this.selectedContentTypeName).subscribe({
      next: (response) => {
        this.dynamicForm = response;
        // Initialize form data
        if (response.fields) {
          response.fields.forEach(field => {
            if (field.defaultValue) {
              this.formData[field.fieldName] = field.defaultValue;
            } else if (field.dataType === 'BOOLEAN') {
              this.formData[field.fieldName] = false;
            } else {
              this.formData[field.fieldName] = '';
            }
          });
        }
        this.loading = false;
      },
      error: (err) => {
        this.error = err.error?.message || 'Erreur lors du chargement du formulaire avec aspects';
        this.loading = false;
      }
    });
  }

  togglePreview(): void {
    this.previewMode = !this.previewMode;
  }

  getFieldsBySection(sectionName?: string) {
    if (!this.dynamicForm?.fields) return [];
    if (!sectionName) {
      return this.dynamicForm.fields.filter(f => !f.section);
    }
    return this.dynamicForm.fields.filter(f => f.section === sectionName);
  }

  getSections(): string[] {
    if (!this.dynamicForm?.fields) return [];
    const sections = new Set<string>();
    this.dynamicForm.fields.forEach(f => {
      if (f.section) sections.add(f.section);
    });
    return Array.from(sections);
  }

  resetForm(): void {
    if (this.dynamicForm?.fields) {
      this.dynamicForm.fields.forEach(field => {
        if (field.defaultValue) {
          this.formData[field.fieldName] = field.defaultValue;
        } else if (field.dataType === 'BOOLEAN') {
          this.formData[field.fieldName] = false;
        } else {
          this.formData[field.fieldName] = '';
        }
      });
    }
  }

  submitForm(): void {
    this.successMessage = 'Formulaire envoyé avec succès ! (Simulation)';
    console.log('Form data:', this.formData);
    setTimeout(() => this.successMessage = '', 3000);
  }

  getUIComponentIcon(uiComponent: string): string {
    const icons: Record<string, string> = {
      'TEXT_INPUT': 'Aa',
      'TEXTAREA': 'T',
      'NUMBER_INPUT': '123',
      'DATE_PICKER': '📅',
      'TIME_PICKER': '⏰',
      'DATETIME_PICKER': '🕐',
      'SELECT': '▼',
      'MULTI_SELECT': '☰',
      'CHECKBOX': '☐',
      'RADIO': '○',
      'TOGGLE': '⭘',
      'FILE_UPLOAD': '📤',
      'RICH_TEXT': '¶',
      'TAG_INPUT': '#'
    };
    return icons[uiComponent] || '?';
  }

  getInputType(dataType: string, uiComponent: string): string {
    if (uiComponent === 'CHECKBOX' || uiComponent === 'TOGGLE') return 'checkbox';
    switch (dataType) {
      case 'INTEGER':
      case 'DECIMAL':
        return 'number';
      case 'DATE':
        return 'date';
      case 'DATETIME':
        return 'datetime-local';
      case 'TIME':
        return 'time';
      default:
        return 'text';
    }
  }
}
