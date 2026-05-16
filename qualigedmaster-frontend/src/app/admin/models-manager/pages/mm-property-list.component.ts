import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ModelsManagerApiService, MmPropertyOwnerType, MmPropertyResponse } from '../../../services/models-manager-api.service';
import { mmPrimeNgListFilter } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-property-list',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, ...mmPrimeNgListFilter],
  templateUrl: './mm-property-list.component.html'
})
export class MmPropertyListComponent implements OnInit {
  ownerType: MmPropertyOwnerType = 'DOCUMENT_TYPE';
  ownerTypes: MmPropertyOwnerType[] = ['DOCUMENT_TYPE', 'ASPECT'];
  ownerId: number | null = null;
  query = '';
  rows: MmPropertyResponse[] = [];
  loading = false;
  error = '';

  constructor(
    private readonly route: ActivatedRoute,
    private readonly api: ModelsManagerApiService
  ) {}

  ngOnInit(): void {
    this.route.queryParamMap.subscribe((qm) => {
      const ot = qm.get('ownerType');
      if (ot === 'DOCUMENT_TYPE' || ot === 'ASPECT') this.ownerType = ot;
      const oid = qm.get('ownerId');
      this.ownerId = oid ? +oid : null;
      if (this.ownerId) this.load();
      else this.rows = [];
    });
  }

  load(): void {
    if (!this.ownerId) return;
    this.loading = true;
    this.error = '';
    this.api.listProperties(this.ownerType, this.ownerId, 0, 200, this.query || undefined).subscribe({
      next: (p) => {
        this.rows = p.content ?? [];
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.error = 'Liste indisponible.';
      }
    });
  }

  get propertyRows(): MmPropertyResponse[] {
    return this.ownerId ? this.rows : [];
  }

  get propertyEmptyHint(): string {
    if (!this.ownerId) {
      return 'Définissez ownerId ou chargez après création de type/aspect.';
    }
    return 'Aucune propriété.';
  }
}
