import { Routes } from '@angular/router';
import { WelcomeComponent } from './welcome/welcome.component';
import { LoginComponent } from './login/login.component';
import { RegisterComponent } from './register/register.component';
import { DashboardComponent } from './dashboard/dashboard.component';
import { DocumentsComponent } from './documents/documents.component';
import { StorageComponent } from './storage/storage.component';
import { MainLayoutComponent } from './layout/main-layout/main-layout.component';
import { authGuardFn } from './guards/auth.guard';
import { AdminGuard } from './guards/admin.guard';
import { UserListComponent } from './users/user-list/user-list.component';
import { UserFormComponent } from './users/user-form/user-form.component';
import { UserProfileComponent } from './users/user-profile/user-profile.component';
import { AdminApprovalComponent } from './admin-approval/admin-approval.component';
import { AiSummaryComponent } from './ai-summary/ai-summary.component';

// Content Types
import { ContentTypeListComponent } from './metadata/content-types/content-type-list/content-type-list.component';
import { ContentTypeFormComponent } from './metadata/content-types/content-type-form/content-type-form.component';
import { ContentTypeDetailComponent } from './metadata/content-types/content-type-detail/content-type-detail.component';

// Metadata Fields
import { FieldListComponent } from './metadata/fields/field-list/field-list.component';
import { FieldFormComponent } from './metadata/fields/field-form/field-form.component';

// Dynamic Forms
import { DynamicFormsComponent } from './metadata/forms/dynamic-forms/dynamic-forms.component';

export const routes: Routes = [
  { path: '', redirectTo: '/welcome', pathMatch: 'full' },
  { path: 'welcome', component: WelcomeComponent },
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },

  // Protected routes
  { path: 'dashboard', component: DashboardComponent, canActivate: [authGuardFn] },
  {
    path: '',
    component: MainLayoutComponent,
    canActivate: [authGuardFn],
    children: [
      { path: 'documents', component: DocumentsComponent },
      { path: 'storage', component: StorageComponent, canActivate: [AdminGuard] }
    ]
  },
  { path: 'ai-summary', component: AiSummaryComponent, canActivate: [authGuardFn] },

  // Admin Routes
  { path: 'admin/approvals', component: AdminApprovalComponent, canActivate: [authGuardFn, AdminGuard] },
  {
    path: 'admin/models-manager',
    canActivate: [authGuardFn, AdminGuard],
    loadChildren: () =>
      import('./admin/models-manager/models-manager.routes').then((m) => m.modelsManagerRoutes)
  },

  // User Management Routes
  { path: 'users', component: UserListComponent, canActivate: [authGuardFn, AdminGuard] },
  { path: 'users/new', component: UserFormComponent, canActivate: [authGuardFn, AdminGuard] },
  { path: 'users/edit/:id', component: UserFormComponent, canActivate: [authGuardFn, AdminGuard] },

  // Profile
  { path: 'profile', component: UserProfileComponent, canActivate: [authGuardFn] },

  // Metadata Management (Admin only)
  { 
    path: 'metadata', 
    canActivate: [authGuardFn, AdminGuard],
    children: [
      // Content Types
      { path: '', redirectTo: 'content-types', pathMatch: 'full' },
      { path: 'content-types', component: ContentTypeListComponent },
      { path: 'content-types/new', component: ContentTypeFormComponent },
      { path: 'content-types/edit/:id', component: ContentTypeFormComponent },
      { path: 'content-types/:id', component: ContentTypeDetailComponent },
      
      // Metadata Fields
      { path: 'fields', component: FieldListComponent },
      { path: 'fields/new', component: FieldFormComponent },
      { path: 'fields/edit/:id', component: FieldFormComponent },
      
      // Dynamic Forms
      { path: 'forms', component: DynamicFormsComponent }
    ]
  }
];
