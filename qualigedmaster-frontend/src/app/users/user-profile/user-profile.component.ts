import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink, Router } from '@angular/router';
import { UserService, User, UserUpdate } from '../../services/user.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-user-profile',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './user-profile.component.html',
  styleUrls: ['./user-profile.component.css']
})
export class UserProfileComponent implements OnInit {
  user: User | null = null;
  isLoading = false;
  isEditing = false;
  errorMessage = '';
  successMessage = '';

  // Form data
  editData: UserUpdate = {};

  // Dashboard layout properties
  userInitials = 'U';
  userFullName = 'Utilisateur';
  userRole = 'Utilisateur';

  constructor(
    private userService: UserService,
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit() {
    this.loadUserProfile();
    this.loadProfile();
  }

  loadUserProfile(): void {
    const user = this.authService.getCurrentUser();
    if (user) {
      this.userFullName = `${user.firstName} ${user.lastName}`;
      this.userInitials = this.getInitials(user.firstName, user.lastName);
      this.userRole = user.role || 'Utilisateur';
    }
  }

  getInitials(firstName: string, lastName: string): string {
    const first = firstName?.charAt(0)?.toUpperCase() || '';
    const last = lastName?.charAt(0)?.toUpperCase() || '';
    return first + last || 'U';
  }

  loadProfile() {
    this.isLoading = true;
    this.errorMessage = '';

    this.userService.getCurrentUserProfile().subscribe({
      next: (user) => {
        this.user = user;
        this.editData = {
          firstName: user.firstName,
          lastName: user.lastName,
          phone: user.phone,
          department: user.department,
          jobTitle: user.jobTitle
        };
        this.isLoading = false;
      },
      error: (error) => {
        console.error('Error loading profile:', error);
        this.errorMessage = 'Erreur lors du chargement du profil';
        this.isLoading = false;
      }
    });
  }

  startEditing() {
    this.isEditing = true;
    this.successMessage = '';
    this.errorMessage = '';
  }

  cancelEditing() {
    this.isEditing = false;
    if (this.user) {
      this.editData = {
        firstName: this.user.firstName,
        lastName: this.user.lastName,
        phone: this.user.phone,
        department: this.user.department,
        jobTitle: this.user.jobTitle
      };
    }
  }

  saveProfile() {
    if (!this.user?.id) return;

    this.isLoading = true;
    this.errorMessage = '';
    this.successMessage = '';

    this.userService.updateUser(this.user.id, this.editData).subscribe({
      next: (updatedUser) => {
        this.user = updatedUser;
        this.isEditing = false;
        this.isLoading = false;
        this.successMessage = 'Profil mis à jour avec succès';
      },
      error: (error) => {
        console.error('Error updating profile:', error);
        this.errorMessage = error.error?.message || 'Erreur lors de la mise à jour';
        this.isLoading = false;
      }
    });
  }

  logout() {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
