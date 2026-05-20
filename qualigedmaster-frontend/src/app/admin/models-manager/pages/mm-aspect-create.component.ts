import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ModelsManagerApiService } from '../../../services/models-manager-api.service';
import { mmPrimeNgForm } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-aspect-create',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, ...mmPrimeNgForm],
  templateUrl: './mm-aspect-create.component.html'
})
export class MmAspectCreateComponent implements OnInit {
  modelId: number | null = null;
  saving = false;
  error = '';

  readonly form = this.fb.group({
    name: ['', Validators.required],
    code: ['', [Validators.required, Validators.pattern(/^[a-zA-Z][a-zA-Z0-9_-]*$/)]],
    description: ['']
  });

  constructor(
    private readonly fb: FormBuilder,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly api: ModelsManagerApiService
  ) {}

  ngOnInit(): void {
    const m = this.route.snapshot.queryParamMap.get('modelId');
    this.modelId = m ? +m : null;
    if (!this.modelId) this.error = 'modelId requis.';
  }

  submit(): void {
    if (!this.modelId || this.form.invalid) return;
    this.saving = true;
    const v = this.form.getRawValue();
    this.api
      .createAspect(this.modelId, {
        name: v.name!,
        code: v.code!,
        description: v.description || undefined
      })
      .subscribe({
        next: () => {
          this.saving = false;
          void this.router.navigate(['/admin/models-manager/aspect-list'], {
            queryParams: { modelId: this.modelId }
          });
        },
        error: (e) => {
          this.saving = false;
          this.error = e?.error?.message ?? 'Erreur création.';
        }
      });
  }
}
