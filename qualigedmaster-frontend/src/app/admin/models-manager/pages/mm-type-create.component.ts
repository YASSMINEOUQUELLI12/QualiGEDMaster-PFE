import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ModelsManagerApiService } from '../../../services/models-manager-api.service';
import { mmPrimeNgForm } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-type-create',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, ...mmPrimeNgForm],
  templateUrl: './mm-type-create.component.html'
})
export class MmTypeCreateComponent implements OnInit {
  modelId: number | null = null;
  saving = false;
  error = '';

  readonly form = this.fb.group({
    name: ['', Validators.required],
    code: ['', [Validators.required, Validators.pattern(/^[a-zA-Z][a-zA-Z0-9_-]*$/)]],
    parentTypeId: [null as number | null],
    description: [''],
    creatable: [true],
    archiveable: [true],
    versionable: [true]
  });

  constructor(
    private readonly fb: FormBuilder,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly api: ModelsManagerApiService
  ) {}

  ngOnInit(): void {
    const mid = this.route.snapshot.queryParamMap.get('modelId');
    this.modelId = mid ? +mid : null;
    if (!this.modelId) {
      this.error = 'Query modelId requis.';
    }
  }

  submit(): void {
    if (!this.modelId || this.form.invalid) return;
    this.saving = true;
    this.error = '';
    const v = this.form.getRawValue();
    let parent: number | undefined;
    const raw = v.parentTypeId as unknown;
    if (typeof raw === 'string' && raw.trim() !== '') parent = parseInt(raw, 10);
    else if (typeof raw === 'number' && !Number.isNaN(raw)) parent = raw;
    this.api
      .createType(this.modelId, {
        name: v.name!,
        code: v.code!,
        parentTypeId: parent,
        description: v.description || undefined,
        creatable: v.creatable ?? undefined,
        archiveable: v.archiveable ?? undefined,
        versionable: v.versionable ?? undefined
      })
      .subscribe({
        next: (t) => {
          this.saving = false;
          void this.router.navigate(['/admin/models-manager/type-details', t.id]);
        },
        error: (err) => {
          this.saving = false;
          this.error = err?.error?.message ?? err?.message ?? 'Création impossible.';
        }
      });
  }
}
