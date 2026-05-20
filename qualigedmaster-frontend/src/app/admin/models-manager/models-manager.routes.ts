import { Routes } from '@angular/router';

import { ModelsManagerShellComponent } from './models-manager-shell.component';

import { MmModelsListComponent } from './pages/mm-models-list.component';
import { MmModelCreateComponent } from './pages/mm-model-create.component';
import { MmModelDetailsComponent } from './pages/mm-model-details.component';
import { MmTypeListComponent } from './pages/mm-type-list.component';
import { MmTypeCreateComponent } from './pages/mm-type-create.component';
import { MmTypeDetailsComponent } from './pages/mm-type-details.component';
import { MmPropertyListComponent } from './pages/mm-property-list.component';
import { MmPropertyCreateComponent } from './pages/mm-property-create.component';
import { MmAspectListComponent } from './pages/mm-aspect-list.component';
import { MmAspectCreateComponent } from './pages/mm-aspect-create.component';
import { MmConstraintListComponent } from './pages/mm-constraint-list.component';
import { MmFormDesignerComponent } from './pages/mm-form-designer.component';
import { MmAssociationManagerComponent } from './pages/mm-association-manager.component';

export const modelsManagerRoutes: Routes = [
  {
    path: '',
    component: ModelsManagerShellComponent,
    children: [
      { path: '', redirectTo: 'models-list', pathMatch: 'full' },
      { path: 'models-list', component: MmModelsListComponent },
      { path: 'model-create', component: MmModelCreateComponent },
      { path: 'model-details/:id', component: MmModelDetailsComponent },
      { path: 'type-list', component: MmTypeListComponent },
      { path: 'type-create', component: MmTypeCreateComponent },
      { path: 'type-details/:id', component: MmTypeDetailsComponent },
      { path: 'property-list', component: MmPropertyListComponent },
      { path: 'property-create', component: MmPropertyCreateComponent },
      { path: 'aspect-list', component: MmAspectListComponent },
      { path: 'aspect-create', component: MmAspectCreateComponent },
      { path: 'constraint-list', component: MmConstraintListComponent },
      { path: 'form-designer', component: MmFormDesignerComponent },
      { path: 'association-manager', component: MmAssociationManagerComponent }
    ]
  }
];
