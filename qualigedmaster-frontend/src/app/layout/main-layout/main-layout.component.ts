import { Component, HostListener, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { AdminService } from '../../services/admin.service';
import { Notification, NotificationService } from '../../services/notification.service';

@Component({
  selector: 'app-main-layout',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive, RouterOutlet],
  templateUrl: './main-layout.component.html',
  styleUrls: ['../../dashboard/dashboard.component.css']
})
export class MainLayoutComponent implements OnInit {
  currentUser: { userId: number; email: string; firstName: string; lastName: string; role?: string } | null = null;
  userInitials = 'U';
  userFullName = 'Utilisateur';
  userRole = 'Utilisateur';
  pendingUsersCount = 0;

  notifications: Notification[] = [];
  unreadCount = 0;
  showNotificationPanel = false;

  constructor(
    private router: Router,
    private authService: AuthService,
    private adminService: AdminService,
    private notificationService: NotificationService
  ) {}

  ngOnInit(): void {
    this.loadUserProfile();
    this.loadPendingUsersCount();
    this.loadNotifications();
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const notificationWrapper = document.querySelector('.notification-wrapper');
    if (notificationWrapper && !notificationWrapper.contains(event.target as Node)) {
      this.showNotificationPanel = false;
    }
  }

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
    this.unreadCount = this.notifications.filter((n) => !n.read).length;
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
        const notification = this.notifications.find((n) => n.id === notificationId);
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
          this.notifications.forEach((n) => (n.read = true));
          this.updateUnreadCount();
        },
        error: (error) => {
          console.error('Error marking all notifications as read:', error);
        }
      });
    }
  }

  getNotificationIcon(type: string): string {
    const icons: Record<string, string> = {
      USER_APPROVED: '✅',
      USER_REJECTED: '❌',
      DOCUMENT_SHARED: '📄',
      TASK_ASSIGNED: '📋',
      DEFAULT: '🔔'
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

    if (diffInMinutes < 1) return "À l'instant";
    if (diffInMinutes < 60) return `Il y a ${diffInMinutes} min`;
    if (diffInHours < 24) return `Il y a ${diffInHours}h`;
    if (diffInDays === 1) return 'Hier';
    return `Il y a ${diffInDays} jours`;
  }

  loadUserProfile(): void {
    this.currentUser = this.authService.getCurrentUser();
    if (this.currentUser) {
      this.userFullName = `${this.currentUser.firstName} ${this.currentUser.lastName}`;
      this.userInitials = this.getInitials(this.currentUser.firstName, this.currentUser.lastName);
      this.userRole = this.currentUser.role || 'USER';
    }
  }

  loadPendingUsersCount(): void {
    if (this.userRole === 'ADMIN') {
      this.adminService.getPendingUsers().subscribe({
        next: (users) => {
          this.pendingUsersCount = users.length;
        },
        error: (error) => {
          console.error('Error loading pending users count:', error);
        }
      });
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
}
