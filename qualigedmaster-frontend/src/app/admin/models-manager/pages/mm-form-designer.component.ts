import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ModelsManagerApiService } from '../../../services/models-manager-api.service';
import { mmPrimeNgJsonEditor } from '../mm-primeng-ui';

@Component({
  selector: 'app-mm-form-designer',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, ...mmPrimeNgJsonEditor],
  templateUrl: './mm-form-designer.component.html'
})
export class MmFormDesignerComponent implements OnInit {
  typeId: number | null = null;
  jsonText =
    '{"type":"example","tabs":[{"id":"main","title":"Principal"}],"fields":[{"code":"title","label":"Titre","dataType":"text","uiHint":"textbox"}]}';
  saving = false;
  error = '';

  constructor(
    private readonly route: ActivatedRoute,
    private readonly api: ModelsManagerApiService
  ) {}

  ngOnInit(): void {
    const t = this.route.snapshot.queryParamMap.get('typeId');
    this.typeId = t ? +t : null;
    if (!this.typeId) {
      this.error = 'Query typeId obligatoire.';
      return;
    }
    this.api.getForm(this.typeId).subscribe({
      next: (f) => {
        try {
          this.jsonText = JSON.stringify(JSON.parse(f.jsonConfig), null, 2);
        } catch {
          this.jsonText = f.jsonConfig;
        }
      },
      error: () => {
        /** pas de formulaire encore */
      }
    });
  }

  save(): void {
    if (!this.typeId) return;
    let cfg: string;
    try {
      cfg = JSON.stringify(JSON.parse(this.jsonText));
      this.jsonText = JSON.stringify(JSON.parse(cfg), null, 2);
    } catch {
      this.error = 'JSON invalide.';
      return;
    }
    this.error = '';
    this.saving = true;
    this.api.upsertForm({ typeId: this.typeId, jsonConfig: cfg }).subscribe({
      next: () => (this.saving = false),
      error: () => {
        this.saving = false;
        this.error = 'Sauvegarde impossible.';
      }
    });
  }
}
