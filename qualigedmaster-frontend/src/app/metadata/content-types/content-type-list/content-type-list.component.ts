import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { MetadataService, ContentTypeResponse, PageResponse } from '../../../services/metadata.service';
import { MetadataNavComponent } from '../../metadata-nav.component';

@Component({
  selector: 'app-content-type-list',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterModule, MetadataNavComponent],
  templateUrl: './content-type-list.component.html',
  styleUrls: ['./content-type-list.component.css']
})
export class ContentTypeListComponent implements OnInit {
  contentTypes: ContentTypeResponse[] = [];
  loading = false;
  error = '';
  successMessage = '';
  
  // Pagination
  currentPage = 0;
  pageSize = 20;
  totalElements = 0;
  totalPages = 0;
  
  // Search
  searchTerm = '';
  filteredContentTypes: ContentTypeResponse[] = [];
  
  // Delete confirmation
  deleteId: number | null = null;
  
  // Icons disponibles
  availableIcons = [
    'file', 'folder', 'document', 'image', 'video', 'audio', 
    'pdf', 'word', 'excel', 'archive', 'code', 'database',
    'invoice', 'contract', 'report', 'presentation', 'email'
  ];
  
  // Couleurs disponibles
  availableColors = [
    '#007bff', '#28a745', '#dc3545', '#ffc107', '#17a2b8',
    '#6f42c1', '#e83e8c', '#20c997', '#fd7e14', '#6c757d'
  ];

  constructor(
    private metadataService: MetadataService,
    private router: Router
  ) {}

  ngOnInit(): void {
    const role = localStorage.getItem('role');
    if (role !== 'ADMIN') {
      this.error = 'Accès réservé aux administrateurs. Connectez-vous avec un compte admin sur ce port.';
      return;
    }
    this.loadContentTypes();
  }

  loadContentTypes(): void {
    this.loading = true;
    this.error = '';
    this.metadataService.getAllContentTypes(this.currentPage, this.pageSize).subscribe({
      next: (response: PageResponse<ContentTypeResponse>) => {
        this.contentTypes = response?.content ?? [];
        this.filteredContentTypes = [...this.contentTypes];
        this.totalElements = response?.totalElements ?? 0;
        this.totalPages = response?.totalPages ?? 0;
        this.loading = false;
      },
      error: (err) => {
        const backendMsg = err.error?.message ?? err.error?.error;
        if (err.status === 404) {
          this.error =
            backendMsg ||
            'API introuvable (404). Vérifiez que metadata-service écoute sur le port 8088, que le proxy (proxy.conf.js) est actif et redémarrez ng serve.';
        } else if (err.status === 0 || err.status === 504 || err.status === 502) {
          this.error =
            'metadata-service injoignable (port 8088). Démarrez-le avec : docker compose up -d metadata-service';
        } else {
          this.error = backendMsg || 'Erreur lors du chargement des types de contenu';
        }
        this.loading = false;
        console.error('Error:', err);
      }
    });
  }

  search(): void {
    if (!this.searchTerm.trim()) {
      this.filteredContentTypes = [...this.contentTypes];
      return;
    }
    const term = this.searchTerm.toLowerCase();
    this.filteredContentTypes = this.contentTypes.filter(ct =>
      ct.technicalName.toLowerCase().includes(term) ||
      ct.displayName.toLowerCase().includes(term) ||
      (ct.description && ct.description.toLowerCase().includes(term)) ||
      (ct.modelTechnicalName && ct.modelTechnicalName.toLowerCase().includes(term))
    );
  }

  confirmDelete(id: number): void {
    this.deleteId = id;
  }

  cancelDelete(): void {
    this.deleteId = null;
  }

  deleteContentType(): void {
    if (!this.deleteId) return;
    
    this.loading = true;
    this.metadataService.deleteContentType(this.deleteId).subscribe({
      next: () => {
        this.successMessage = 'Type de contenu supprimé avec succès';
        this.deleteId = null;
        this.loadContentTypes();
        setTimeout(() => this.successMessage = '', 3000);
      },
      error: (err) => {
        this.error = err.error?.message || 'Erreur lors de la suppression';
        this.loading = false;
        this.deleteId = null;
      }
    });
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages) return;
    this.currentPage = page;
    this.loadContentTypes();
  }

  goToCreate(): void {
    this.router.navigate(['/metadata/content-types/new']);
  }

  goToEdit(id: number): void {
    this.router.navigate(['/metadata/content-types/edit', id]);
  }

  goToDetail(id: number): void {
    this.router.navigate(['/metadata/content-types', id]);
  }

  getStatusClass(status: string): string {
    switch (status) {
      case 'ACTIVE': return 'status-active';
      case 'DRAFT': return 'status-draft';
      case 'DEPRECATED': return 'status-deprecated';
      default: return '';
    }
  }
}
