import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';

import { ModelsManagerApiService, MmPropertyOwnerType } from '../../../services/models-manager-api.service';
import { mmPrimeNgForm } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-property-create',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, ...mmPrimeNgForm],
  templateUrl: './mm-property-create.component.html'
})
export class MmPropertyCreateComponent implements OnInit {
  saving = false;
  error = '';
  readonly ownerChoices: MmPropertyOwnerType[] = ['DOCUMENT_TYPE', 'ASPECT'];

  readonly form = this.fb.group({
    ownerType: ['DOCUMENT_TYPE' as MmPropertyOwnerType, Validators.required],
    ownerId: [null as number | null, Validators.required],
    name: ['', Validators.required],
    code: ['', [Validators.required, Validators.pattern(/^[a-zA-Z][a-zA-Z0-9_-]*$/)]],
    dataType: ['text', Validators.required],
    required: [false],
    searchable: [true],
    indexed: [true],
    multiple: [false],
    uniqueField: [false],
    defaultValue: [''],
    displayOrder: [0],
    uiHint: ['']
  });

  constructor(
    private readonly fb: FormBuilder,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly api: ModelsManagerApiService
  ) {}

  ngOnInit(): void {
    const q = this.route.snapshot.queryParamMap;
    const ot = q.get('ownerType');
    if (ot === 'DOCUMENT_TYPE' || ot === 'ASPECT') this.form.patchValue({ ownerType: ot });
    const oid = q.get('ownerId');
    if (oid) this.form.patchValue({ ownerId: +oid });
  }

  submit(): void {
    if (this.form.invalid) return;
    const rawOid: unknown = this.form.get('ownerId')?.value;
    let ownerId: number | null = null;
    if (typeof rawOid === 'string') {
      const t = rawOid.trim();
      if (t) ownerId = parseInt(t, 10);
    } else if (typeof rawOid === 'number') {
      ownerId = rawOid;
    }
    if (ownerId == null || Number.isNaN(ownerId)) return;
    this.saving = true;
    const v = this.form.getRawValue();
    const ownerType = v.ownerType as MmPropertyOwnerType;
    this.api
      .createProperty({
        ownerType,
        ownerId,
        name: v.name!,
        code: v.code!,
        dataType: v.dataType!,
        required: !!v.required,
        searchable: !!v.searchable,
        indexed: !!v.indexed,
        multiple: !!v.multiple,
        uniqueField: !!v.uniqueField,
        defaultValue: v.defaultValue || undefined,
        displayOrder: (v.displayOrder as number | undefined) ?? undefined,
        uiHint: v.uiHint || undefined
      })
      .subscribe({
        next: () => {
          this.saving = false;
          void this.router.navigate(['/admin/models-manager/property-list'], {
            queryParams: { ownerType, ownerId }
          });
        },
        error: (e) => {
          this.saving = false;
          this.error = e?.error?.message ?? 'Erreur.';
        }
      });
  }
}
