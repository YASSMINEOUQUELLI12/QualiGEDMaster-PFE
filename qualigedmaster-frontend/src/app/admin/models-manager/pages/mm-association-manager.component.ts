import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { FormsModule } from '@angular/forms';
import {
  ModelsManagerApiService,
  MmAssociationResponse,
  MmAssociationType
} from '../../../services/models-manager-api.service';
import { mmPrimeNgListFilter } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-association-manager',
  standalone: true,
  imports: [CommonModule, FormsModule, ...mmPrimeNgListFilter],
  templateUrl: './mm-association-manager.component.html'
})
export class MmAssociationManagerComponent implements OnInit {
  sourceTypeId: number | null = null;
  targetTypeId: number | null = null;
  assocType: MmAssociationType = 'PEER';
  types: MmAssociationType[] = ['PEER', 'CHILD'];
  rows: MmAssociationResponse[] = [];
  error = '';

  constructor(
    private readonly route: ActivatedRoute,
    private readonly api: ModelsManagerApiService
  ) {}

  ngOnInit(): void {
    this.route.queryParamMap.subscribe((q) => {
      const s = q.get('sourceTypeId');
      this.sourceTypeId = s ? +s : null;
      this.load();
    });
  }

  load(): void {
    if (!this.sourceTypeId) {
      this.rows = [];
      return;
    }
    this.error = '';
    this.api.listAssociations(this.sourceTypeId, 0, 100).subscribe({
      next: (p) => (this.rows = p.content ?? []),
      error: () => (this.error = 'Associations indisponibles.')
    });
  }

  create(): void {
    if (!this.sourceTypeId || !this.targetTypeId) return;
    this.api
      .createAssociation({
        sourceTypeId: this.sourceTypeId,
        targetTypeId: this.targetTypeId,
        associationType: this.assocType
      })
      .subscribe({ next: () => this.load(), error: () => (this.error = 'Création impossible.') });
  }

  rm(id: number): void {
    this.api.deleteAssociation(id).subscribe({ next: () => this.load() });
  }

  get associationRows(): MmAssociationResponse[] {
    return this.sourceTypeId ? this.rows : [];
  }

  get associationEmptyHint(): string {
    if (this.sourceTypeId === null) {
      return 'Ajoutez sourceTypeId dans la query string.';
    }
    return 'Aucune ligne.';
  }
}
