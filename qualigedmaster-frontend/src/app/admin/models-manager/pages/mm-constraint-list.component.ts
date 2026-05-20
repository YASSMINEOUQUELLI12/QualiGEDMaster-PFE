import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { FormsModule } from '@angular/forms';

import {
  ModelsManagerApiService,
  MmConstraintResponse,
  MmConstraintType
} from '../../../services/models-manager-api.service';
import { mmPrimeNgListFilter } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-constraint-list',
  standalone: true,
  imports: [CommonModule, FormsModule, ...mmPrimeNgListFilter],
  templateUrl: './mm-constraint-list.component.html'
})
export class MmConstraintListComponent implements OnInit {
  propertyId: number | null = null;
  rows: MmConstraintResponse[] = [];
  loading = false;
  error = '';

  types: MmConstraintType[] = ['LIST', 'REGEX', 'MINMAX'];
  newType: MmConstraintType = 'LIST';
  valuesJson = '';
  regexPattern = '';
  minValue: number | null = null;
  maxValue: number | null = null;
  errMsg = '';

  constructor(
    private readonly route: ActivatedRoute,
    private readonly api: ModelsManagerApiService
  ) {}

  ngOnInit(): void {
    this.route.queryParamMap.subscribe((q) => {
      const pid = q.get('propertyId');
      this.propertyId = pid ? +pid : null;
      this.load();
    });
  }

  load(): void {
    if (!this.propertyId) {
      this.rows = [];
      return;
    }
    this.loading = true;
    this.error = '';
    this.api.listConstraints(this.propertyId).subscribe({
      next: (rows) => {
        this.rows = rows;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.error = 'Contraintes indisponibles.';
      }
    });
  }

  add(): void {
    if (!this.propertyId) return;
    const body = {
      propertyId: this.propertyId,
      constraintType: this.newType,
      valuesJson: this.valuesJson.trim() ? this.valuesJson : undefined,
      regexPattern: this.regexPattern.trim() ? this.regexPattern : undefined,
      minValue: this.minValue ?? undefined,
      maxValue: this.maxValue ?? undefined,
      errorMessage: this.errMsg.trim() ? this.errMsg : undefined
    };
    this.api.createConstraint(body).subscribe({ next: () => this.load() });
  }

  rm(id: number): void {
    this.api.deleteConstraint(id).subscribe({ next: () => this.load() });
  }

  get constraintRows(): MmConstraintResponse[] {
    return this.propertyId ? this.rows : [];
  }

  get constraintEmptyHint(): string {
    if (this.propertyId === null) {
      return 'Définir propertyId.';
    }
    return 'Aucune contrainte.';
  }
}
