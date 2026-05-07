import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { UserService, User } from '../../services/user.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-user-list',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './user-list.component.html',
  styleUrls: ['./user-list.component.css']
})
export class UserListComponent implements OnInit {
  users: User[] = [];
  isLoading = false;
  errorMessage = '';
  currentUser: any = null;
  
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
    this.currentUser = this.authService.getCurrentUser();
    this.loadUserProfile();
    this.loadUsers();
  }
  
  loadUserProfile(): void {
    const user = this.authService.getCurrentUser();
    if (user) {
      this.userFullName = `${user.firstName} ${user.lastName}`;
      this.userInitials = this.getInitials(user.firstName, user.lastName);
    }
  }
  
  getInitials(firstName: string, lastName: string): string {
    const first = firstName?.charAt(0)?.toUpperCase() || '';
    const last = lastName?.charAt(0)?.toUpperCase() || '';
    return first + last || 'U';
  }

  loadUsers() {
    this.isLoading = true;
    this.errorMessage = '';

    this.userService.getAllUsers().subscribe({
      next: (users) => {
        this.users = users;
        this.isLoading = false;
      },
      error: (error) => {
        console.error('Error loading users:', error);
        this.errorMessage = 'Erreur lors du chargement des utilisateurs';
        this.isLoading = false;
      }
    });
  }

  deleteUser(id: number | undefined) {
    if (!id) return;
    
    if (confirm('Êtes-vous sûr de vouloir supprimer cet utilisateur ?')) {
      this.userService.deleteUser(id).subscribe({
        next: () => {
          this.users = this.users.filter(u => u.id !== id);
        },
        error: (error) => {
          console.error('Error deleting user:', error);
          this.errorMessage = 'Erreur lors de la suppression';
        }
      });
    }
  }

  editUser(id: number | undefined) {
    if (id) {
      this.router.navigate(['/users/edit', id]);
    }
  }

  isAdmin(): boolean {
    return this.currentUser?.role === 'ADMIN';
  }
  
  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }
}
