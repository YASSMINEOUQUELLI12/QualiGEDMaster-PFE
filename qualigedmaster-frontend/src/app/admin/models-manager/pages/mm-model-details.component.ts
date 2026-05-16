import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';

import {
  ModelsManagerApiService,
  MmModelResponse,
  MmModelVersionResponse,
  MmModelStatus
} from '../../../services/models-manager-api.service';
import { mmPrimeNgListFilter } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-model-details',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, ...mmPrimeNgListFilter],
  templateUrl: './mm-model-details.component.html'
})
export class MmModelDetailsComponent implements OnInit {
  id!: number;
  row: MmModelResponse | null = null;
  versions: MmModelVersionResponse[] = [];
  loading = false;
  error = '';
  exportDraft = '';

  readonly statusChoices: MmModelStatus[] = ['DRAFT', 'ACTIVE', 'DISABLED'];

  constructor(
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly api: ModelsManagerApiService
  ) {}

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (!idParam) {
      void this.router.navigate(['/admin/models-manager/models-list']);
      return;
    }
    this.id = +idParam;
    this.loadAll();
  }

  loadAll(): void {
    this.loading = true;
    this.error = '';
    this.api.getModel(this.id).subscribe({
      next: (m) => {
        this.row = m;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.error = err?.error?.message ?? err?.message ?? 'Modèle introuvable.';
      }
    });
    this.api.modelVersions(this.id, 0, 20).subscribe({
      next: (page) => (this.versions = page.content ?? [])
    });
  }

  activate(active: boolean): void {
    this.api.setModelActive(this.id, active).subscribe({ next: (m) => (this.row = m) });
  }

  patchStatus(status: string): void {
    this.api.setModelStatus(this.id, status as MmModelStatus).subscribe({ next: (m) => (this.row = m) });
  }

  exportJson(): void {
    this.api.exportModel(this.id).subscribe({
      next: (txt) => {
        this.exportDraft = txt;
        const blob = new Blob([txt], { type: 'application/json;charset=utf-8' });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `${this.row?.code ?? 'model'}-export.json`;
        a.click();
        URL.revokeObjectURL(url);
      },
      error: () => alert('Export impossible.')
    });
  }

  previewExport(): void {
    this.api.exportModel(this.id).subscribe({
      next: (t) => (this.exportDraft = t),
      error: () => (this.exportDraft = '(erreur export)')
    });
  }

  confirmDelete(): void {
    if (!confirm('Supprimer ce modèle ?')) return;
    this.api.deleteModel(this.id).subscribe({
      next: () => void this.router.navigate(['/admin/models-manager/models-list']),
      error: (e) => alert(e?.error?.message ?? 'Suppression impossible')
    });
  }
}
