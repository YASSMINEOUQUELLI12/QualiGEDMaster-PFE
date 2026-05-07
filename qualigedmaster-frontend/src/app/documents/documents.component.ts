import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { DocumentModel, DocumentService, DocumentStatus } from '../services/document.service';
import { AuthService } from '../services/auth.service';

@Component({
  selector: 'app-documents',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './documents.component.html',
  styleUrls: ['./documents.component.css', '../dashboard/dashboard.component.css']
})
export class DocumentsComponent implements OnInit {
  documents: DocumentModel[] = [];
  titleSearch = '';
  typeSearch = '';
  isFileTypeMenuOpen = false;

  readonly fileTypeOptions = [
    { label: 'Tous les types', value: '', iconClass: 'type-icon-all' },
    { label: 'PDF', value: 'PDF', iconClass: 'type-icon-pdf' },
    { label: 'Image', value: 'Image', iconClass: 'type-icon-image' },
    { label: 'Word', value: 'Word', iconClass: 'type-icon-word' },
    { label: 'Excel', value: 'Excel', iconClass: 'type-icon-excel' }
  ];
  readonly documentTypeOptions = [
    { label: 'PDF', value: 'PDF' },
    { label: 'Excel', value: 'Excel' },
    { label: 'Image', value: 'Image' },
    { label: 'Word', value: 'Word' }
  ];

  newDocument = {
    title: '',
    type: '',
    author: ''
  };

  selectedFiles: Record<number, File> = {};
  loading = false;
  errorMessage = '';

  currentUser: { userId: number; email: string; firstName: string; lastName: string } | null = null;
  userInitials = 'U';
  userFullName = 'Utilisateur';
  userRole = 'Utilisateur';

  constructor(
    private documentService: DocumentService,
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.loadUserProfile();
    this.loadDocuments();
  }

  loadUserProfile(): void {
    this.currentUser = this.authService.getCurrentUser();
    if (this.currentUser) {
      this.userFullName = `${this.currentUser.firstName} ${this.currentUser.lastName}`;
      this.userInitials = this.getInitials(this.currentUser.firstName, this.currentUser.lastName);
      this.userRole = 'Utilisateur';
    }
  }

  getInitials(firstName: string, lastName: string): string {
    const first = firstName?.charAt(0)?.toUpperCase() || '';
    const last = lastName?.charAt(0)?.toUpperCase() || '';
    return first + last || 'U';
  }

  loadDocuments(): void {
    this.loading = true;
    this.errorMessage = '';
    this.documentService.getDocuments(this.titleSearch, this.typeSearch).subscribe({
      next: (data) => {
        this.documents = data;
        this.loading = false;
      },
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur lors du chargement des documents';
        this.loading = false;
      }
    });
  }

  createDocument(): void {
    if (!this.newDocument.title || !this.newDocument.type || !this.newDocument.author) {
      this.errorMessage = 'Veuillez remplir titre, type et auteur.';
      return;
    }
    this.documentService.createDocument(this.newDocument).subscribe({
      next: () => {
        this.newDocument = { title: '', type: '', author: '' };
        this.loadDocuments();
      },
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur lors de la création du document';
      }
    });
  }

  onFileSelected(event: Event, documentId: number): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      this.selectedFiles[documentId] = input.files[0];
    }
  }

  upload(documentId: number): void {
    const file = this.selectedFiles[documentId];
    if (!file) {
      this.errorMessage = 'Veuillez sélectionner un fichier avant upload.';
      return;
    }
    this.documentService.uploadDocument(documentId, file).subscribe({
      next: () => this.loadDocuments(),
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur lors de l’upload';
      }
    });
  }

  updateStatus(documentId: number, statut: DocumentStatus): void {
    this.documentService.changeStatus(documentId, statut).subscribe({
      next: () => this.loadDocuments(),
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur de changement de statut';
      }
    });
  }

  deleteDocument(documentId: number): void {
    this.documentService.deleteDocument(documentId).subscribe({
      next: () => this.loadDocuments(),
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur lors de la suppression';
      }
    });
  }

  goDashboard(event?: Event): void {
    if (event) {
      event.preventDefault();
    }
    this.router.navigate(['/dashboard']);
  }

  goToDocuments(event?: Event): void {
    if (event) {
      event.preventDefault();
    }
    this.router.navigate(['/documents']);
  }

  get selectedFileTypeLabel(): string {
    const current = this.fileTypeOptions.find((option) => option.value === this.typeSearch);
    return current?.label || 'Tous les types';
  }

  get selectedFileTypeIconClass(): string {
    const current = this.fileTypeOptions.find((option) => option.value === this.typeSearch);
    return current?.iconClass || 'type-icon-all';
  }

  toggleFileTypeMenu(): void {
    this.isFileTypeMenuOpen = !this.isFileTypeMenuOpen;
  }

  selectFileType(value: string): void {
    this.typeSearch = value;
    this.isFileTypeMenuOpen = false;
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  canChangeStatus(doc: DocumentModel): boolean {
    return doc.statut === 'EN_ATTENTE';
  }

  statusLabel(statut: DocumentStatus): string {
    switch (statut) {
      case 'EN_ATTENTE':
        return 'En attente';
      case 'VALIDE':
        return 'Validé';
      case 'REJETE':
        return 'Rejeté';
      default:
        return statut;
    }
  }

  statusClass(statut: DocumentStatus): string {
    switch (statut) {
      case 'EN_ATTENTE':
        return 'status-pending';
      case 'VALIDE':
        return 'status-validated';
      case 'REJETE':
        return 'status-rejected';
      default:
        return '';
    }
  }

  getDocumentTypeClass(type: string): string {
    const value = (type || '').trim().toLowerCase();
    if (value.includes('pdf')) return 'pdf';
    if (value.includes('excel') || value.includes('xls')) return 'excel';
    if (value.includes('image') || value.includes('img') || value.includes('png') || value.includes('jpg')) return 'image';
    if (value.includes('word') || value.includes('doc')) return 'word';
    return 'default';
  }

  getDocumentTypeIcon(type: string): string {
    switch (this.getDocumentTypeClass(type)) {
      case 'pdf':
        return 'PDF';
      case 'excel':
        return 'XLS';
      case 'image':
        return 'IMG';
      case 'word':
        return 'DOC';
      default:
        return 'FILE';
    }
  }

  getFileTypeIconClass(type: string): string {
    switch (this.getDocumentTypeClass(type)) {
      case 'pdf':
        return 'type-icon-pdf';
      case 'excel':
        return 'type-icon-excel';
      case 'image':
        return 'type-icon-image';
      case 'word':
        return 'type-icon-word';
      default:
        return 'type-icon-all';
    }
  }

  getDocumentTypeLabel(type: string): string {
    switch (this.getDocumentTypeClass(type)) {
      case 'pdf':
        return 'PDF';
      case 'image':
        return 'IMAGE';
      case 'excel':
        return 'EXCEL';
      case 'word':
        return 'WORD';
      default:
        return (type || 'TYPE').toUpperCase();
    }
  }
}
