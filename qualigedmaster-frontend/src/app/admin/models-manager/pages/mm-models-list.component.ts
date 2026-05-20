import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import {
  ModelsManagerApiService,
  MmModelResponse
} from '../../../services/models-manager-api.service';
import { mmPrimeNgList } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-models-list',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, ...mmPrimeNgList],
  templateUrl: './mm-models-list.component.html'
})
export class MmModelsListComponent implements OnInit {
  rows: MmModelResponse[] = [];
  loading = false;
  error = '';
  query = '';
  total = 0;
  page = 0;
  size = 20;

  constructor(private readonly api: ModelsManagerApiService) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.error = '';
    this.api.listModels(this.page, this.size, this.query || undefined).subscribe({
      next: (resp) => {
        this.rows = resp.content ?? [];
        this.total = resp.totalElements ?? 0;
        this.loading = false;
      },
      error: (err) => {
        this.loading = false;
        this.error = err?.error?.message ?? err?.message ?? 'Impossible de charger les modèles.';
      }
    });
  }

  search(): void {
    this.page = 0;
    this.load();
  }

  prev(): void {
    if (this.page > 0) {
      this.page--;
      this.load();
    }
  }

  next(): void {
    if ((this.page + 1) * this.size < this.total) {
      this.page++;
      this.load();
    }
  }

  get pageHint(): string {
    if (this.total === 0) return '0 résultats';
    return `Page ${this.page + 1} · ${this.rows.length} éléments · ${this.total} au total`;
  }
}
