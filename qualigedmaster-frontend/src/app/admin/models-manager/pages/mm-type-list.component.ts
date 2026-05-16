import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import {
  ModelsManagerApiService,
  MmDocumentTypeResponse,
  MmModelResponse
} from '../../../services/models-manager-api.service';
import { mmPrimeNgListFilter } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-type-list',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, ...mmPrimeNgListFilter],
  templateUrl: './mm-type-list.component.html'
})
export class MmTypeListComponent implements OnInit {
  models: MmModelResponse[] = [];
  modelId: number | null = null;
  query = '';
  rows: MmDocumentTypeResponse[] = [];
  loading = false;
  error = '';
  total = 0;
  page = 0;
  size = 20;

  constructor(
    private readonly api: ModelsManagerApiService,
    private readonly route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    this.api.listModels(0, 200).subscribe({
      next: (p) => (this.models = p.content ?? [])
    });
    this.route.queryParamMap.subscribe((qm) => {
      const mid = qm.get('modelId');
      this.modelId = mid ? +mid : null;
      this.page = 0;
      if (this.modelId) this.load();
      else {
        this.rows = [];
        this.total = 0;
      }
    });
  }

  load(): void {
    if (!this.modelId) return;
    this.loading = true;
    this.error = '';
    this.api.listTypes(this.modelId, this.page, this.size, this.query || undefined).subscribe({
      next: (resp) => {
        this.rows = resp.content ?? [];
        this.total = resp.totalElements ?? 0;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.error = err?.error?.message ?? err?.message ?? 'Erreur types.';
      }
    });
  }

  search(): void {
    this.page = 0;
    this.load();
  }

  onModelPick(): void {
    this.page = 0;
    if (this.modelId) this.load();
    else {
      this.rows = [];
      this.total = 0;
    }
  }

  prev(): void {
    if (!this.modelId || this.page === 0) return;
    this.page--;
    this.load();
  }

  next(): void {
    if (!this.modelId || (this.page + 1) * this.size >= this.total) return;
    this.page++;
    this.load();
  }

  get pageHint(): string {
    if (!this.modelId || this.total === 0) return this.modelId ? '0 types' : '—';
    return `${this.rows.length} / ${this.total} — page ${this.page + 1}`;
  }

  get modelSelectOptions(): { label: string; value: number | null }[] {
    return [
      { label: '— choisir —', value: null },
      ...this.models.map((m) => ({ label: `${m.code} · ${m.name}`, value: m.id }))
    ];
  }
}
