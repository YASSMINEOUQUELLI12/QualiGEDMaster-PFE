import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AdminService, PendingUser } from '../services/admin.service';
import { NotificationService } from '../services/notification.service';

@Component({
  selector: 'app-admin-approval',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './admin-approval.component.html',
  styleUrls: ['./admin-approval.component.css']
})
export class AdminApprovalComponent implements OnInit {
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
    private adminService: AdminService,
    private notificationService: NotificationService
  ) {}

  ngOnInit(): void {
    this.loadPendingUsers();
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
