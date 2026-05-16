import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ModelsManagerApiService, MmAspectResponse } from '../../../services/models-manager-api.service';
import { mmPrimeNgList } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-aspect-list',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, ...mmPrimeNgList],
  templateUrl: './mm-aspect-list.component.html'
})
export class MmAspectListComponent implements OnInit {
  modelId: number | null = null;
  query = '';
  rows: MmAspectResponse[] = [];
  loading = false;
  error = '';

  constructor(
    private readonly route: ActivatedRoute,
    private readonly api: ModelsManagerApiService
  ) {}

  ngOnInit(): void {
    this.route.queryParamMap.subscribe((qm) => {
      const m = qm.get('modelId');
      this.modelId = m ? +m : null;
      this.load();
    });
  }

  load(): void {
    if (!this.modelId) {
      this.rows = [];
      return;
    }
    this.loading = true;
    this.error = '';
    this.api.listAspects(this.modelId, 0, 200, this.query || undefined).subscribe({
      next: (p) => {
        this.rows = p.content ?? [];
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.error = 'Liste aspects impossible.';
      }
    });
  }

  get aspectRows(): MmAspectResponse[] {
    return this.modelId ? this.rows : [];
  }

  get aspectEmptyHint(): string {
    if (!this.modelId) {
      return 'Fournissez modelId dans la query string.';
    }
    return 'Aucun aspect.';
  }
}
