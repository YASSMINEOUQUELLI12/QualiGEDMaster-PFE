import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../services/auth.service';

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
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    this.loadUserProfile();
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

  onDocumentClick(doc: Document) {
    console.log('Document clicked:', doc);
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
