import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { MetadataService, MetadataFieldRequest, MetadataFieldResponse, ContentTypeResponse } from '../../../services/metadata.service';

@Component({
  selector: 'app-field-form',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './field-form.component.html',
  styleUrls: ['./field-form.component.css']
})
export class FieldFormComponent implements OnInit {
  isEditMode = false;
  fieldId: number | null = null;
  loading = false;
  saving = false;
  error = '';
  successMessage = '';

  contentTypes: ContentTypeResponse[] = [];

  form: MetadataFieldRequest = {
    fieldName: '',
    label: '',
    dataType: 'STRING',
    uiComponent: 'TEXT_INPUT',
    required: false,
    searchable: true,
    filterable: true,
    sortable: true,
    indexed: false,
    unique: false,
    readOnly: false,
    hidden: false
  };

  dataTypes = [
    { value: 'STRING', label: 'String', description: 'Texte court' },
    { value: 'TEXT', label: 'Text', description: 'Texte long' },
    { value: 'INTEGER', label: 'Integer', description: 'Nombre entier' },
    { value: 'DECIMAL', label: 'Decimal', description: 'Nombre décimal' },
    { value: 'BOOLEAN', label: 'Boolean', description: 'Vrai/Faux' },
    { value: 'DATE', label: 'Date', description: 'Date' },
    { value: 'DATETIME', label: 'DateTime', description: 'Date et heure' },
    { value: 'TIME', label: 'Time', description: 'Heure' },
    { value: 'ENUM', label: 'Enum', description: 'Liste de valeurs' },
    { value: 'LIST', label: 'List', description: 'Liste d\'éléments' },
    { value: 'MAP', label: 'Map', description: 'Paires clé-valeur' },
    { value: 'REFERENCE', label: 'Reference', description: 'Référence à un autre objet' }
  ];

  uiComponents = [
    { value: 'TEXT_INPUT', label: 'Champ texte', dataTypes: ['STRING'] },
    { value: 'TEXTAREA', label: 'Zone de texte', dataTypes: ['TEXT', 'STRING'] },
    { value: 'NUMBER_INPUT', label: 'Nombre', dataTypes: ['INTEGER', 'DECIMAL'] },
    { value: 'DATE_PICKER', label: 'Date', dataTypes: ['DATE'] },
    { value: 'TIME_PICKER', label: 'Heure', dataTypes: ['TIME'] },
    { value: 'DATETIME_PICKER', label: 'Date et heure', dataTypes: ['DATETIME'] },
    { value: 'SELECT', label: 'Sélection', dataTypes: ['STRING', 'ENUM'] },
    { value: 'MULTI_SELECT', label: 'Multi-sélection', dataTypes: ['LIST', 'ENUM'] },
    { value: 'CHECKBOX', label: 'Case à cocher', dataTypes: ['BOOLEAN'] },
    { value: 'RADIO', label: 'Bouton radio', dataTypes: ['ENUM', 'STRING'] },
    { value: 'TOGGLE', label: 'Interrupteur', dataTypes: ['BOOLEAN'] },
    { value: 'FILE_UPLOAD', label: 'Téléchargement', dataTypes: ['STRING'] },
    { value: 'RICH_TEXT', label: 'Texte riche', dataTypes: ['TEXT'] },
    { value: 'TAG_INPUT', label: 'Tags', dataTypes: ['LIST', 'STRING'] }
  ];

  get filteredUIComponents() {
    return this.uiComponents.filter(ui => 
      ui.dataTypes.includes(this.form.dataType) || ui.dataTypes.length === 0
    );
  }

  constructor(
    private metadataService: MetadataService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.loadContentTypes();
    
    this.route.params.subscribe(params => {
      if (params['id']) {
        this.fieldId = +params['id'];
        this.isEditMode = true;
        this.loadField(this.fieldId);
      }
    });

    this.route.queryParams.subscribe(params => {
      if (params['contentTypeId']) {
        this.form.contentTypeId = +params['contentTypeId'];
      }
      if (params['contentTypeName']) {
        this.form.contentTypeName = params['contentTypeName'];
      }
    });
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

  loadField(id: number): void {
    this.loading = true;
    this.metadataService.getFieldById(id).subscribe({
      next: (response) => {
        this.form = {
          fieldName: response.fieldName,
          label: response.label,
          placeholder: response.placeholder,
          dataType: response.dataType,
          uiComponent: response.uiComponent,
          required: response.required,
          searchable: response.searchable || false,
          filterable: response.filterable || false,
          sortable: response.sortable || false,
          indexed: response.indexed || false,
          unique: response.unique || false,
          readOnly: response.readOnly || false,
          hidden: response.hidden || false,
          defaultValue: response.defaultValue,
          helpText: response.helpText,
          tooltip: response.tooltip,
          contentTypeId: response.contentTypeId,
          contentTypeName: response.contentTypeName
        };
        this.loading = false;
      },
      error: (err) => {
        this.error = err.error?.message || 'Erreur lors du chargement';
        this.loading = false;
      }
    });
  }

  onDataTypeChange(): void {
    // Reset UI component if not compatible with new data type
    const compatible = this.uiComponents.find(ui => 
      ui.value === this.form.uiComponent && ui.dataTypes.includes(this.form.dataType)
    );
    if (!compatible && this.filteredUIComponents.length > 0) {
      this.form.uiComponent = this.filteredUIComponents[0].value;
    }
  }

  save(): void {
    if (!this.form.fieldName || !this.form.label) {
      this.error = 'Le nom du champ et le label sont obligatoires';
      return;
    }

    if (!/^[a-z][a-z0-9_]*$/.test(this.form.fieldName)) {
      this.error = 'Le nom du champ doit contenir uniquement des lettres minuscules, chiffres et underscores';
      return;
    }

    this.saving = true;
    this.error = '';

    const request = this.isEditMode 
      ? this.metadataService.updateField(this.fieldId!, this.form)
      : this.metadataService.createField(this.form);

    request.subscribe({
      next: () => {
        this.successMessage = this.isEditMode 
          ? 'Champ mis à jour avec succès'
          : 'Champ créé avec succès';
        this.saving = false;
        setTimeout(() => {
          this.router.navigate(['/metadata/fields']);
        }, 1500);
      },
      error: (err) => {
        this.error = err.error?.message || 'Erreur lors de l\'enregistrement';
        this.saving = false;
      }
    });
  }

  cancel(): void {
    this.router.navigate(['/metadata/fields']);
  }
}
