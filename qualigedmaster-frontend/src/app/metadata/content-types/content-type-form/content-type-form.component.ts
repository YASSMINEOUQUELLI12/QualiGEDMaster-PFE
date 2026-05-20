import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import {
  MetadataService,
  ContentTypeRequest,
  MetadataModelResponse
} from '../../../services/metadata.service';

@Component({
  selector: 'app-content-type-form',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './content-type-form.component.html',
  styleUrls: ['./content-type-form.component.css']
})
export class ContentTypeFormComponent implements OnInit {
  isEditMode = false;
  contentTypeId: number | null = null;
  loading = false;
  saving = false;
  error = '';
  successMessage = '';

  form: ContentTypeRequest = {
    technicalName: '',
    displayName: '',
    description: '',
    icon: 'file',
    color: '#2563eb',
    displayOrder: 0,
    modelTechnicalName: ''
  };

  models: MetadataModelResponse[] = [];

  availableIcons = [
    { value: 'file', label: 'Fichier' },
    { value: 'folder', label: 'Dossier' },
    { value: 'document', label: 'Document' },
    { value: 'image', label: 'Image' },
    { value: 'video', label: 'Vidéo' },
    { value: 'audio', label: 'Audio' },
    { value: 'pdf', label: 'PDF' },
    { value: 'word', label: 'Word' },
    { value: 'excel', label: 'Excel' },
    { value: 'archive', label: 'Archive' },
    { value: 'code', label: 'Code' },
    { value: 'database', label: 'Base de données' },
    { value: 'invoice', label: 'Facture' },
    { value: 'contract', label: 'Contrat' },
    { value: 'report', label: 'Rapport' },
    { value: 'email', label: 'Email' }
  ];

  availableColors = [
    { value: '#2563eb', label: 'Bleu' },
    { value: '#16a34a', label: 'Vert' },
    { value: '#dc2626', label: 'Rouge' },
    { value: '#ca8a04', label: 'Jaune' },
    { value: '#0891b2', label: 'Cyan' },
    { value: '#7c3aed', label: 'Violet' },
    { value: '#db2777', label: 'Rose' },
    { value: '#059669', label: 'Émeraude' },
    { value: '#ea580c', label: 'Orange' },
    { value: '#475569', label: 'Gris' }
  ];

  constructor(
    private metadataService: MetadataService,
    private route: ActivatedRoute,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.route.params.subscribe(params => {
      if (params['id']) {
        this.contentTypeId = +params['id'];
        this.isEditMode = true;
        this.loadContentType(this.contentTypeId);
      } else {
        this.loadModelsForCreate();
      }
    });
  }

  private loadModelsForCreate(): void {
    this.loading = true;
    this.error = '';
    this.metadataService.getAllMetadataModels(0, 200).subscribe({
      next: (page) => {
        this.models = page.content ?? [];
        if (this.models.length > 0) {
          this.form.modelTechnicalName = this.models[0].technicalName;
        } else {
          this.form.modelTechnicalName = '';
        }
        this.loading = false;
      },
      error: (err) => {
        this.error = this.formatSaveError(err);
        this.loading = false;
      }
    });
  }

  loadContentType(id: number): void {
    this.loading = true;
    this.metadataService.getContentTypeById(id).subscribe({
      next: (response) => {
        this.form = {
          technicalName: response.technicalName,
          displayName: response.displayName,
          description: response.description || '',
          icon: response.icon || 'file',
          color: response.color || '#2563eb',
          displayOrder: response.displayOrder || 0,
          parentTypeId: response.parentTypeId,
          modelTechnicalName: response.modelTechnicalName || ''
        };
        this.loading = false;
      },
      error: (err) => {
        this.error = err.error?.message || 'Erreur lors du chargement';
        this.loading = false;
      }
    });
  }

  onIconChange(icon: string): void {
    this.form.icon = icon;
  }

  onColorChange(color: string): void {
    this.form.color = color;
  }

  save(): void {
    this.form.technicalName = (this.form.technicalName || '').trim();
    if (this.form.modelTechnicalName) {
      this.form.modelTechnicalName = this.form.modelTechnicalName.trim();
    }
    if (this.form.displayName) {
      this.form.displayName = this.form.displayName.trim();
    }

    if (!this.form.technicalName || !this.form.displayName) {
      this.error = 'Le nom technique et le nom d\'affichage sont obligatoires';
      return;
    }

    // Validate technical name format
    if (!/^[a-z][a-z0-9_]*$/.test(this.form.technicalName)) {
      this.error = 'Le nom technique doit contenir uniquement des lettres minuscules, chiffres et underscores, et commencer par une lettre';
      return;
    }

    if (!this.isEditMode && !this.form.modelTechnicalName?.trim()) {
      this.error = 'Veuillez sélectionner un modèle de métadonnées.';
      return;
    }

    this.saving = true;
    this.error = '';

    const request = this.isEditMode 
      ? this.metadataService.updateContentType(this.contentTypeId!, this.form)
      : this.metadataService.createContentType(this.form);

    request.subscribe({
      next: (response) => {
        this.successMessage = this.isEditMode 
          ? 'Type de contenu mis à jour avec succès'
          : 'Type de contenu créé avec succès';
        this.saving = false;
        setTimeout(() => {
          this.router.navigate(['/metadata/content-types']);
        }, 1500);
      },
      error: (err) => {
        this.error = this.formatSaveError(err);
        this.saving = false;
      }
    });
  }

  private formatSaveError(err: unknown): string {
    const e = err as { error?: { message?: string; errors?: Record<string, string> } };
    const fieldErrors = e.error?.errors;
    if (fieldErrors && typeof fieldErrors === 'object') {
      const parts = Object.entries(fieldErrors).map(([k, v]) => `${k}: ${v}`);
      if (parts.length > 0) {
        return parts.join(' · ');
      }
    }
    return e.error?.message || 'Erreur lors de l\'enregistrement';
  }

  cancel(): void {
    this.router.navigate(['/metadata/content-types']);
  }
}
