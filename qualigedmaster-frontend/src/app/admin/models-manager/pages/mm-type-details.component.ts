import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import {
  ModelsManagerApiService,
  MmDocumentTypeResponse,
  MmMandatoryAspectResponse,
  MmPropertyResponse
} from '../../../services/models-manager-api.service';
import { mmPrimeNgList } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-type-details',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, ...mmPrimeNgList],
  templateUrl: './mm-type-details.component.html'
})
export class MmTypeDetailsComponent implements OnInit {
  id!: number;
  typeRow: MmDocumentTypeResponse | null = null;
  props: MmPropertyResponse[] = [];
  mand: MmMandatoryAspectResponse[] = [];
  dynamicForm: unknown = null;
  newAspectId: number | null = null;
  error = '';

  constructor(
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly api: ModelsManagerApiService
  ) {}

  ngOnInit(): void {
    const p = this.route.snapshot.paramMap.get('id');
    if (!p) {
      void this.router.navigate(['/admin/models-manager/type-list']);
      return;
    }
    this.id = +p;
    this.refresh();
  }

  refresh(): void {
    this.error = '';
    this.api.getType(this.id).subscribe({
      next: (t) => (this.typeRow = t),
      error: () => (this.error = 'Type introuvable.')
    });
    this.api.listProperties('DOCUMENT_TYPE', this.id, 0, 200).subscribe({
      next: (pg) => (this.props = pg.content ?? [])
    });
    this.api.listMandatory(this.id).subscribe({ next: (l) => (this.mand = l) });
    this.api.getDynamicForm(this.id).subscribe({
      next: (j) => (this.dynamicForm = j),
      error: () => (this.dynamicForm = null)
    });
  }

  addMandatory(): void {
    if (!this.newAspectId) return;
    this.api
      .addMandatory({ typeId: this.id, aspectId: this.newAspectId })
      .subscribe({ next: () => this.refresh() });
  }

  rmMandatory(aspectId: number): void {
    this.api.removeMandatory(this.id, aspectId).subscribe({ next: () => this.refresh() });
  }
}
