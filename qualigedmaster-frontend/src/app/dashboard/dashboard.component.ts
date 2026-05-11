import { Component, OnInit, HostListener } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { AdminService } from '../services/admin.service';
import { NotificationService, Notification } from '../services/notification.service';

interface Document {
  id: number;
  name: string;
  type: string;
  size: string;
  date: string;
  status: 'validé' | 'en attente' | 'archivé';
}

interface Activity {
  id: number;
  action: string;
  document: string;
  user: string;
  time: string;
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.css']
})
export class DashboardComponent implements OnInit {
  currentUser: { userId: number; email: string; firstName: string; lastName: string } | null = null;
  userInitials = 'U';
  userFullName = 'Utilisateur';
  userRole = 'Utilisateur';
  pendingUsersCount = 0;

  // Notification properties
  notifications: Notification[] = [];
  unreadCount = 0;
  showNotificationPanel = false;

  stats = [
    {
      icon: '📁',
      label: 'Documents Total',
      value: '1,234',
      change: '+12%',
      trend: 'up'
    },
    {
      icon: '✅',
      label: 'Validés',
      value: '856',
      change: '+8%',
      trend: 'up'
    },
    {
      icon: '⏳',
      label: 'En Attente',
      value: '234',
      change: '-5%',
      trend: 'down'
    },
    {
      icon: '📦',
      label: 'Archivés',
      value: '144',
      change: '+3%',
      trend: 'up'
    }
  ];

  quickActions = [
    { icon: '📤', label: 'Importer', action: 'upload' },
    { icon: '➕', label: 'Nouveau', action: 'new' },
    { icon: '🔍', label: 'Rechercher', action: 'search' },
    { icon: '📊', label: 'Rapports', action: 'reports' }
  ];

  recentDocuments: Document[] = [
    { id: 1, name: 'Contrat_Client_2024.pdf', type: 'PDF', size: '2.4 MB', date: '28/04/2026', status: 'validé' },
    { id: 2, name: 'Facture_Mars_2024.xlsx', type: 'Excel', size: '856 KB', date: '27/04/2026', status: 'en attente' },
    { id: 3, name: 'Presentation_Projet.pptx', type: 'PowerPoint', size: '5.2 MB', date: '26/04/2026', status: 'validé' },
    { id: 4, name: 'Rapport_Annuel_2023.docx', type: 'Word', size: '1.8 MB', date: '25/04/2026', status: 'archivé' },
    { id: 5, name: 'Budget_Q2_2024.pdf', type: 'PDF', size: '980 KB', date: '24/04/2026', status: 'en attente' }
  ];

  recentActivities: Activity[] = [
    { id: 1, action: 'Ajouté', document: 'Contrat_Client_2024.pdf', user: 'Marie Dubois', time: 'Il y a 2h' },
    { id: 2, action: 'Modifié', document: 'Facture_Mars_2024.xlsx', user: 'Jean Martin', time: 'Il y a 3h' },
    { id: 3, action: 'Validé', document: 'Presentation_Projet.pptx', user: 'Sophie Laurent', time: 'Il y a 5h' },
    { id: 4, action: 'Archivé', document: 'Rapport_Annuel_2023.docx', user: 'Pierre Durand', time: 'Il y a 1j' }
  ];

  menuOpen = false;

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

  loadUserProfile(): void {
    this.currentUser = this.authService.getCurrentUser();
    if (this.currentUser) {
      this.userFullName = `${this.currentUser.firstName} ${this.currentUser.lastName}`;
      this.userInitials = this.getInitials(this.currentUser.firstName, this.currentUser.lastName);
      this.userRole = (this.currentUser as any).role || 'USER';
      console.log('User role loaded:', this.userRole); // Debug log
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

  toggleMenu() {
    this.menuOpen = !this.menuOpen;
  }

  onQuickAction(action: string) {
    console.log('Action:', action);
  }

  onRecentDocumentClick(doc: Document) {
    this.router.navigate(['/documents'], {
      queryParams: {
        selected: doc.id
      }
    });
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  getStatusClass(status: string): string {
    const statusClasses: { [key: string]: string } = {
      'validé': 'status-validated',
      'en attente': 'status-pending',
      'archivé': 'status-archived'
    };
    return statusClasses[status] || '';
  }

  getFileIcon(type: string): string {
    const icons: { [key: string]: string } = {
      'PDF': '📄',
      'Excel': '📊',
      'Word': '📝',
      'PowerPoint': '📽️'
    };
    return icons[type] || '📎';
  }

  getRandomHeight(min: number, max: number): number {
    return min + Math.random() * (max - min);
  }
}
