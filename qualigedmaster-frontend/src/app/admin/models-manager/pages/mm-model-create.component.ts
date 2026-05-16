import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import {
  ModelsManagerApiService,
  MmModelStatus
} from '../../../services/models-manager-api.service';
import { mmPrimeNgForm } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-model-create',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, ...mmPrimeNgForm],
  templateUrl: './mm-model-create.component.html'
})
export class MmModelCreateComponent {
  saving = false;
  error = '';

  readonly statusOpts: { label: string; value: MmModelStatus }[] = [
    { label: 'Brouillon', value: 'DRAFT' },
    { label: 'Actif', value: 'ACTIVE' },
    { label: 'Désactivé', value: 'DISABLED' }
  ];

  readonly form = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(255)]],
    code: ['', [Validators.required, Validators.pattern(/^[a-zA-Z][a-zA-Z0-9_-]*$/)]],
    namespace: ['', [Validators.required, Validators.maxLength(128)]],
    description: ['', Validators.maxLength(2000)],
    version: ['1.0.0'],
    status: [{ value: 'DRAFT' as MmModelStatus, disabled: false }, Validators.required],
    active: [false]
  });

  constructor(
    private readonly fb: FormBuilder,
    private readonly api: ModelsManagerApiService,
    private readonly router: Router
  ) {}

  submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) {
      return;
    }
    this.saving = true;
    this.error = '';
    const v = this.form.getRawValue();
    this.api
      .createModel({
        name: v.name!,
        code: v.code!,
        namespace: v.namespace!,
        description: v.description || undefined,
        version: v.version || undefined,
        status: v.status!,
        active: v.active ?? false
      })
      .subscribe({
        next: (created) => {
          this.saving = false;
          void this.router.navigate(['/admin/models-manager/model-details', created.id]);
        },
        error: (err) => {
          this.saving = false;
          this.error = err?.error?.message ?? err?.message ?? 'Création impossible.';
        }
      });
  }
}
