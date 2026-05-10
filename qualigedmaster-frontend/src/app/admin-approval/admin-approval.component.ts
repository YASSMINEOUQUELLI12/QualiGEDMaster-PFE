import { Component, OnInit, HostListener } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AdminService, PendingUser } from '../services/admin.service';
import { AuthService } from '../services/auth.service';
import { NotificationService, Notification } from '../services/notification.service';

@Component({
  selector: 'app-admin-approval',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './admin-approval.component.html',
  styleUrls: ['./admin-approval.component.css']
})
export class AdminApprovalComponent implements OnInit {
  // User profile properties
  currentUser: { userId: number; email: string; firstName: string; lastName: string } | null = null;
  userInitials = 'U';
  userFullName = 'Utilisateur';
  userRole = 'Utilisateur';

  // Notification properties
  notifications: Notification[] = [];
  unreadCount = 0;
  showNotificationPanel = false;

  // Approval properties
  pendingUsers: PendingUser[] = [];
  selectedUser: PendingUser | null = null;
  selectedRole: 'USER' | 'ADMIN' | 'AUDITEUR' = 'USER';
  rejectReason: string = '';
  isLoading: boolean = false;
  successMessage: string = '';
  errorMessage: string = '';
  showApproveModal: boolean = false;
  showRejectModal: boolean = false;
  showDetailsModal: boolean = false;

  constructor(
    private router: Router,
    private authService: AuthService,
    private adminService: AdminService,
    private notificationService: NotificationService
  ) {}

  ngOnInit(): void {
    this.loadUserProfile();
    this.loadPendingUsers();
    this.loadNotifications();
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const notificationWrapper = document.querySelector('.notification-wrapper');
    if (notificationWrapper && !notificationWrapper.contains(event.target as Node)) {
      this.showNotificationPanel = false;
    }
  }

  loadPendingUsers(): void {
    this.isLoading = true;
    this.adminService.getPendingUsers().subscribe({
      next: (users) => {
        this.pendingUsers = users;
        this.isLoading = false;
      },
      error: (error) => {
        console.error('Error loading pending users:', error);
        this.errorMessage = 'Erreur lors du chargement des utilisateurs en attente';
        this.isLoading = false;
      }
    });
  }

  openApproveModal(user: PendingUser): void {
    this.selectedUser = user;
    this.selectedRole = 'USER';
    this.showApproveModal = true;
  }

  openRejectModal(user: PendingUser): void {
    this.selectedUser = user;
    this.rejectReason = '';
    this.showRejectModal = true;
  }

  openDetailsModal(user: PendingUser): void {
    this.selectedUser = user;
    this.showDetailsModal = true;
  }

  closeModals(): void {
    this.showApproveModal = false;
    this.showRejectModal = false;
    this.showDetailsModal = false;
    this.selectedUser = null;
  }

  approveUser(): void {
    if (!this.selectedUser) return;

    this.isLoading = true;
    this.adminService.approveUser(this.selectedUser.id, this.selectedRole).subscribe({
      next: (response) => {
        this.successMessage = `Utilisateur ${this.selectedUser?.firstName} ${this.selectedUser?.lastName} approuvé avec succès !`;
        this.closeModals();
        this.loadPendingUsers();
        this.isLoading = false;
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (error) => {
        console.error('Error approving user:', error);
        this.errorMessage = error.error?.message || 'Erreur lors de l\'approbation de l\'utilisateur';
        this.isLoading = false;
        setTimeout(() => this.errorMessage = '', 3000);
      }
    });
  }

  rejectUser(): void {
    if (!this.selectedUser) return;

    this.isLoading = true;
    this.adminService.rejectUser(this.selectedUser.id, this.rejectReason || undefined).subscribe({
      next: (response) => {
        this.successMessage = `Demande de ${this.selectedUser?.firstName} ${this.selectedUser?.lastName} refusée.`;
        this.closeModals();
        this.loadPendingUsers();
        this.isLoading = false;
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (error) => {
        console.error('Error rejecting user:', error);
        this.errorMessage = error.error?.message || 'Erreur lors du refus de l\'utilisateur';
        this.isLoading = false;
        setTimeout(() => this.errorMessage = '', 3000);
      }
    });
  }

  // User profile methods
  loadUserProfile(): void {
    this.currentUser = this.authService.getCurrentUser();
    if (this.currentUser) {
      this.userFullName = `${this.currentUser.firstName} ${this.currentUser.lastName}`;
      this.userInitials = this.getInitials(this.currentUser.firstName, this.currentUser.lastName);
      this.userRole = (this.currentUser as any).role || 'USER';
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

  // Notification methods
  loadNotifications(): void {
    const userId = this.authService.getCurrentUser()?.userId;
    if (userId) {
      this.notificationService.getUserNotifications(userId).subscribe({
        next: (notifications) => {
          this.notifications = notifications;
          this.updateUnreadCount();
        },
        error: (error) => {
          console.error('Error loading notifications:', error);
        }
      });
    }
  }

  updateUnreadCount(): void {
    this.unreadCount = this.notifications.filter(n => !n.read).length;
  }

  toggleNotificationPanel(): void {
    this.showNotificationPanel = !this.showNotificationPanel;
    if (this.showNotificationPanel) {
      this.loadNotifications();
    }
  }

  markAsRead(notificationId: number): void {
    this.notificationService.markAsRead(notificationId).subscribe({
      next: () => {
        const notification = this.notifications.find(n => n.id === notificationId);
        if (notification) {
          notification.read = true;
          this.updateUnreadCount();
        }
      },
      error: (error) => {
        console.error('Error marking notification as read:', error);
      }
    });
  }

  markAllAsRead(): void {
    const userId = this.authService.getCurrentUser()?.userId;
    if (userId) {
      this.notificationService.markAllAsRead(userId).subscribe({
        next: () => {
          this.notifications.forEach(n => n.read = true);
          this.updateUnreadCount();
        },
        error: (error) => {
          console.error('Error marking all notifications as read:', error);
        }
      });
    }
  }

  getNotificationIcon(type: string): string {
    const icons: { [key: string]: string } = {
      'USER_APPROVED': '✅',
      'USER_REJECTED': '❌',
      'DOCUMENT_SHARED': '📄',
      'TASK_ASSIGNED': '📋',
      'DEFAULT': '🔔'
    };
    return icons[type] || icons['DEFAULT'];
  }

  formatNotificationTime(dateString: string): string {
    if (!dateString) return '';
    const date = new Date(dateString);
    const now = new Date();
    const diffInMs = now.getTime() - date.getTime();
    const diffInMinutes = Math.floor(diffInMs / 60000);
    const diffInHours = Math.floor(diffInMs / 3600000);
    const diffInDays = Math.floor(diffInMs / 86400000);

    if (diffInMinutes < 1) return 'À l\'instant';
    if (diffInMinutes < 60) return `Il y a ${diffInMinutes} min`;
    if (diffInHours < 24) return `Il y a ${diffInHours}h`;
    if (diffInDays === 1) return 'Hier';
    return `Il y a ${diffInDays} jours`;
  }

  formatDate(dateString: string): string {
    if (!dateString) return '-';
    const date = new Date(dateString);
    return date.toLocaleDateString('fr-FR', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  }
}
