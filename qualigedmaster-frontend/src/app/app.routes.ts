import { Routes } from '@angular/router';
import { WelcomeComponent } from './welcome/welcome.component';
import { LoginComponent } from './login/login.component';
import { RegisterComponent } from './register/register.component';
import { DashboardComponent } from './dashboard/dashboard.component';
import { authGuardFn } from './guards/auth.guard';
import { AdminGuard } from './guards/admin.guard';
import { UserListComponent } from './users/user-list/user-list.component';
import { UserFormComponent } from './users/user-form/user-form.component';
import { UserProfileComponent } from './users/user-profile/user-profile.component';
import { AdminApprovalComponent } from './admin-approval/admin-approval.component';
import { DocumentsComponent } from './documents/documents.component';

export const routes: Routes = [
  { path: '', redirectTo: '/welcome', pathMatch: 'full' },
  { path: 'welcome', component: WelcomeComponent },
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  { path: 'dashboard', component: DashboardComponent, canActivate: [authGuardFn] },
  { path: 'documents', component: DocumentsComponent, canActivate: [authGuardFn] },

  // Admin Routes (protected - ADMIN only)
  { path: 'admin/approvals', component: AdminApprovalComponent, canActivate: [authGuardFn, AdminGuard] },

  // User Management Routes (protected - ADMIN only)
  { path: 'users', component: UserListComponent, canActivate: [authGuardFn, AdminGuard] },
  { path: 'users/new', component: UserFormComponent, canActivate: [authGuardFn, AdminGuard] },
  { path: 'users/edit/:id', component: UserFormComponent, canActivate: [authGuardFn, AdminGuard] },
  { path: 'profile', component: UserProfileComponent, canActivate: [authGuardFn] }
];
