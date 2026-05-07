import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { UserService, User, UserUpdate } from '../../services/user.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-user-form',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './user-form.component.html',
  styleUrls: ['./user-form.component.css']
})
export class UserFormComponent implements OnInit {
  user: User = {
    email: '',
    password: '',
    username: '',
    firstName: '',
    lastName: '',
    phone: '',
    role: 'USER',
    department: '',
    jobTitle: '',
    active: true
  };
  
  isEditMode = false;
  userId: number | null = null;
  isLoading = false;
  errorMessage = '';
  successMessage = '';
  roles = ['USER', 'ADMIN'];

  // Dashboard layout properties
  userInitials = 'U';
  userFullName = 'Utilisateur';
  userRole = 'Utilisateur';

  constructor(
    private userService: UserService,
    private route: ActivatedRoute,
    private router: Router,
    private authService: AuthService
  ) {}

  ngOnInit() {
    this.loadUserProfile();
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.isEditMode = true;
      this.userId = parseInt(id, 10);
      this.loadUser(this.userId);
    }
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

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  loadUser(id: number) {
    this.isLoading = true;
    this.userService.getUserById(id).subscribe({
      next: (user) => {
        this.user = { ...user };
        this.isLoading = false;
      },
      error: (error) => {
        console.error('Error loading user:', error);
        this.errorMessage = 'Erreur lors du chargement de l\'utilisateur';
        this.isLoading = false;
      }
    });
  }

  onSubmit() {
    this.isLoading = true;
    this.errorMessage = '';
    this.successMessage = '';

    if (this.isEditMode && this.userId) {
      // Update user
      const updateData: UserUpdate = {
        firstName: this.user.firstName,
        lastName: this.user.lastName,
        phone: this.user.phone,
        role: this.user.role,
        department: this.user.department,
        jobTitle: this.user.jobTitle,
        active: this.user.active
      };

      this.userService.updateUser(this.userId, updateData).subscribe({
        next: () => {
          this.successMessage = 'Utilisateur mis à jour avec succès';
          this.isLoading = false;
          setTimeout(() => this.router.navigate(['/users']), 1500);
        },
        error: (error) => {
          console.error('Error updating user:', error);
          this.errorMessage = error.error?.message || 'Erreur lors de la mise à jour';
          this.isLoading = false;
        }
      });
    } else {
      // Create user
      this.userService.createUser(this.user).subscribe({
        next: () => {
          this.successMessage = 'Utilisateur créé avec succès';
          this.isLoading = false;
          setTimeout(() => this.router.navigate(['/users']), 1500);
        },
        error: (error) => {
          console.error('Error creating user:', error);
          this.errorMessage = error.error?.message || 'Erreur lors de la création';
          this.isLoading = false;
        }
      });
    }
  }

  onCancel() {
    this.router.navigate(['/users']);
  }
}
