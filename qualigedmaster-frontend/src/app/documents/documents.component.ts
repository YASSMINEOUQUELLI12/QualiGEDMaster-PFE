import { Component, OnInit, HostListener, ViewChild, ElementRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { DocumentModel, DocumentService, DocumentStatus } from '../services/document.service';
import { AuthService } from '../services/auth.service';
import { ConversionService } from '../services/conversion.service';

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
  authorSearch = '';
  statusSearch: DocumentStatus | '' = '';
  fromDateSearch = '';
  toDateSearch = '';
  showArchived = false;
  showTrash = false;
  isFileTypeMenuOpen = false;
  totalDocuments = 0;

  get hasRelevanceScores(): boolean {
    return this.documents.some((d) => d.relevanceScore != null);
  }

  isConsultModalOpen = false;
  consultedDocument: DocumentModel | null = null;

  isEditModalOpen = false;
  editingDocumentId: number | null = null;
  editDocument = { title: '', type: '', author: '', description: '', contenu: '' };

  readonly fileTypeOptions = [
    { label: 'Tous les types', value: '', iconClass: 'type-icon-all' },
    { label: 'PDF', value: 'PDF', iconClass: 'type-icon-pdf' },
    { label: 'Image', value: 'Image', iconClass: 'type-icon-image' },
    { label: 'Word', value: 'Word', iconClass: 'type-icon-word' },
    { label: 'Excel', value: 'Excel', iconClass: 'type-icon-excel' }
  ];
  readonly documentTypeOptions: { label: string; value: string; iconSrc: string }[] = [
    { label: 'Word', value: 'Word', iconSrc: 'assets/wordlogo.png' },
    { label: 'PDF', value: 'PDF', iconSrc: 'assets/pdf-file-format.png' },
    { label: 'Image', value: 'Image', iconSrc: 'assets/image.png' },
    { label: 'Excel', value: 'Excel', iconSrc: 'assets/logo%20(2).png' }
  ];

  newDocument = {
    title: '',
    type: '',
    author: ''
  };

  selectedNewDocumentFile: File | null = null;
  /** Propositions de conversion après sélection de fichier. */
  showDocxConversionOffer = false;
  showPdfConversionOffer = false;
  showImageConversionOffer = false;
  showExcelConversionOffer = false;
  /** PDF → Word (.docx) ou Excel (.xlsx). */
  pdfTargetFormat: 'DOCX' | 'XLSX' = 'DOCX';
  convertingToPdf = false;
  loading = false;
  errorMessage = '';

  /** Menu « Type » nouveau document (icônes assets). */
  isCreateTypeMenuOpen = false;
  @ViewChild('createTypeRoot') createTypeRoot?: ElementRef<HTMLElement>;

  currentUser: { userId: number; email: string; firstName: string; lastName: string } | null = null;
  userInitials = 'U';
  userFullName = 'Utilisateur';
  userRole = 'Utilisateur';

  constructor(
    private documentService: DocumentService,
    private conversionService: ConversionService,
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.loadUserProfile();
    this.loadDocuments();
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(ev: MouseEvent): void {
    if (!this.isCreateTypeMenuOpen) {
      return;
    }
    const root = this.createTypeRoot?.nativeElement;
    const t = ev.target;
    if (root && t instanceof Node && !root.contains(t)) {
      this.isCreateTypeMenuOpen = false;
    }
  }

  toggleCreateTypeMenu(event: Event): void {
    event.stopPropagation();
    this.isCreateTypeMenuOpen = !this.isCreateTypeMenuOpen;
  }

  selectCreateDocumentType(value: string, event?: Event): void {
    event?.stopPropagation();
    this.newDocument.type = value;
    this.isCreateTypeMenuOpen = false;
  }

  getSelectedCreateTypeOption(): { label: string; value: string; iconSrc: string } | undefined {
    return this.documentTypeOptions.find((o) => o.value === this.newDocument.type);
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
    this.documentService
      .getDocuments({
        title: this.titleSearch,
        type: this.typeSearch,
        author: this.authorSearch,
        status: this.statusSearch,
        fromDate: this.fromDateSearch || undefined,
        toDate: this.toDateSearch || undefined,
        archived: this.showArchived,
        deleted: this.showTrash,
        page: 0,
        size: 200
      })
      .subscribe({
        next: (data) => {
          this.documents = data.items || [];
          this.totalDocuments = data.totalElements || this.documents.length;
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
    const upload$ = this.selectedNewDocumentFile
      ? this.documentService.uploadNewDocument(this.selectedNewDocumentFile, this.newDocument)
      : this.documentService.createDocument(this.newDocument);
    upload$.subscribe({
      next: () => {
        this.newDocument = { title: '', type: '', author: '' };
        this.selectedNewDocumentFile = null;
        this.showDocxConversionOffer = false;
        this.showPdfConversionOffer = false;
        this.showImageConversionOffer = false;
        this.showExcelConversionOffer = false;
        this.loadDocuments();
      },
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur lors de la création du document';
      }
    });
  }

  onNewDocumentFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      const file = input.files[0];
      if (!this.isAllowedFileType(file)) {
        this.errorMessage = 'Formats autorisés : PDF, DOC, DOCX, XLS, XLSX, JPG, JPEG, PNG.';
        this.showDocxConversionOffer = false;
        this.showPdfConversionOffer = false;
        this.showImageConversionOffer = false;
        this.showExcelConversionOffer = false;
        return;
      }
      this.errorMessage = '';
      this.selectedNewDocumentFile = file;
      this.showDocxConversionOffer = this.isDocxFile(file);
      this.showPdfConversionOffer = this.isPdfFile(file);
      this.showImageConversionOffer = this.isRasterImageFile(file);
      this.showExcelConversionOffer = this.isExcelFile(file);
      if (!this.showPdfConversionOffer) {
        this.pdfTargetFormat = 'DOCX';
      }
    }
  }

  keepDocxWithoutConversion(): void {
    this.showDocxConversionOffer = false;
  }

  keepPdfWithoutConversion(): void {
    this.showPdfConversionOffer = false;
  }

  keepImageWithoutConversion(): void {
    this.showImageConversionOffer = false;
  }

  keepExcelWithoutConversion(): void {
    this.showExcelConversionOffer = false;
  }

  convertSelectedExcelToPdf(): void {
    const file = this.selectedNewDocumentFile;
    if (!file || !this.isExcelFile(file)) {
      return;
    }
    this.convertingToPdf = true;
    this.errorMessage = '';
    this.conversionService.convertFile(file, 'PDF').subscribe({
      next: ({ blob, fileName, contentType }) => {
        const convertedName = fileName || this.suggestExcelToPdfName(file.name);
        this.selectedNewDocumentFile = new File([blob], convertedName, { type: contentType || 'application/pdf' });
        this.newDocument.type = this.detectTypeFromFileName(convertedName);
        if (!this.newDocument.title?.trim()) {
          this.newDocument.title = this.fileBaseNameWithoutExtension(convertedName);
        }
        this.triggerDownload(blob, convertedName);
        this.showExcelConversionOffer = false;
        this.convertingToPdf = false;
      },
      error: (e: Error) => {
        this.errorMessage = e?.message || 'Erreur lors de la conversion du document';
        this.convertingToPdf = false;
      }
    });
  }

  convertSelectedExcelToDocx(): void {
    const file = this.selectedNewDocumentFile;
    if (!file || !this.isExcelFile(file)) {
      return;
    }
    this.convertingToPdf = true;
    this.errorMessage = '';
    this.conversionService.convertFile(file, 'DOCX').subscribe({
      next: ({ blob, fileName, contentType }) => {
        const convertedName = fileName || this.suggestExcelToDocxName(file.name);
        this.selectedNewDocumentFile = new File([blob], convertedName, {
          type: contentType || 'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
        });
        this.newDocument.type = this.detectTypeFromFileName(convertedName);
        if (!this.newDocument.title?.trim()) {
          this.newDocument.title = this.fileBaseNameWithoutExtension(convertedName);
        }
        this.triggerDownload(blob, convertedName);
        this.showExcelConversionOffer = false;
        this.convertingToPdf = false;
      },
      error: (e: Error) => {
        this.errorMessage = e?.message || 'Erreur lors de la conversion du document';
        this.convertingToPdf = false;
      }
    });
  }

  setPdfTargetFormat(fmt: 'DOCX' | 'XLSX'): void {
    this.pdfTargetFormat = fmt;
  }

  convertSelectedDocxToPdf(): void {
    const file = this.selectedNewDocumentFile;
    if (!file || !this.isDocxFile(file)) {
      return;
    }
    this.convertingToPdf = true;
    this.errorMessage = '';
    this.conversionService.convertFile(file, 'PDF').subscribe({
      next: ({ blob, fileName, contentType }) => {
        const convertedName = fileName || this.suggestPdfFileName(file.name);
        this.selectedNewDocumentFile = new File([blob], convertedName, { type: contentType || 'application/pdf' });
        this.newDocument.type = this.detectTypeFromFileName(convertedName);
        if (!this.newDocument.title?.trim()) {
          this.newDocument.title = this.fileBaseNameWithoutExtension(convertedName);
        }
        this.triggerDownload(blob, convertedName);
        this.showDocxConversionOffer = false;
        this.convertingToPdf = false;
      },
      error: (e: Error) => {
        this.errorMessage = e?.message || 'Erreur lors de la conversion du document';
        this.convertingToPdf = false;
      }
    });
  }

  convertSelectedPdf(): void {
    const file = this.selectedNewDocumentFile;
    if (!file || !this.isPdfFile(file)) {
      return;
    }
    this.convertingToPdf = true;
    this.errorMessage = '';
    this.conversionService.convertFile(file, this.pdfTargetFormat).subscribe({
      next: ({ blob, fileName, contentType }) => {
        const convertedName = fileName || this.suggestFileName(file.name, this.pdfTargetFormat);
        this.selectedNewDocumentFile = new File([blob], convertedName, { type: contentType || 'application/octet-stream' });
        this.newDocument.type = this.detectTypeFromFileName(convertedName);
        if (!this.newDocument.title?.trim()) {
          this.newDocument.title = this.fileBaseNameWithoutExtension(convertedName);
        }
        this.triggerDownload(blob, convertedName);
        this.showPdfConversionOffer = false;
        this.convertingToPdf = false;
      },
      error: (e: Error) => {
        this.errorMessage = e?.message || 'Erreur lors de la conversion du document';
        this.convertingToPdf = false;
      }
    });
  }

  convertSelectedImageToPdf(): void {
    const file = this.selectedNewDocumentFile;
    if (!file || !this.isRasterImageFile(file)) {
      return;
    }
    this.convertingToPdf = true;
    this.errorMessage = '';
    this.conversionService.convertFile(file, 'PDF').subscribe({
      next: ({ blob, fileName, contentType }) => {
        const convertedName = fileName || this.suggestImageToPdfName(file.name);
        this.selectedNewDocumentFile = new File([blob], convertedName, { type: contentType || 'application/pdf' });
        this.newDocument.type = this.detectTypeFromFileName(convertedName);
        if (!this.newDocument.title?.trim()) {
          this.newDocument.title = this.fileBaseNameWithoutExtension(convertedName);
        }
        this.triggerDownload(blob, convertedName);
        this.showImageConversionOffer = false;
        this.convertingToPdf = false;
      },
      error: (e: Error) => {
        this.errorMessage = e?.message || 'Erreur lors de la conversion du document';
        this.convertingToPdf = false;
      }
    });
  }

  convertSelectedImageToDocxOcr(): void {
    const file = this.selectedNewDocumentFile;
    if (!file || !this.isRasterImageFile(file)) {
      return;
    }
    this.convertingToPdf = true;
    this.errorMessage = '';
    this.conversionService.convertFile(file, 'DOCX').subscribe({
      next: ({ blob, fileName, contentType }) => {
        const convertedName = fileName || this.suggestImageToDocxName(file.name);
        this.selectedNewDocumentFile = new File([blob], convertedName, {
          type: contentType || 'application/vnd.openxmlformats-officedocument.wordprocessingml.document'
        });
        this.newDocument.type = this.detectTypeFromFileName(convertedName);
        if (!this.newDocument.title?.trim()) {
          this.newDocument.title = this.fileBaseNameWithoutExtension(convertedName);
        }
        this.triggerDownload(blob, convertedName);
        this.showImageConversionOffer = false;
        this.convertingToPdf = false;
      },
      error: (e: Error) => {
        this.errorMessage = e?.message || 'Erreur lors de la conversion du document';
        this.convertingToPdf = false;
      }
    });
  }

  getRasterImageFormatLabel(): string {
    const n = this.selectedNewDocumentFile?.name?.toLowerCase() || '';
    if (n.endsWith('.png')) return 'PNG';
    if (n.endsWith('.jpg') || n.endsWith('.jpeg')) return 'JPEG';
    return 'Image';
  }

  getExcelFormatLabel(): string {
    const n = this.selectedNewDocumentFile?.name?.toLowerCase() || '';
    if (n.endsWith('.xlsx')) return 'XLSX';
    if (n.endsWith('.xls')) return 'XLS';
    return 'Excel';
  }

  private isExcelFile(file: File): boolean {
    const n = file.name.toLowerCase();
    return n.endsWith('.xlsx') || n.endsWith('.xls');
  }

  private suggestExcelToPdfName(originalName: string): string {
    const base = originalName.replace(/\.(xlsx|xls)$/i, '');
    return `${base}.pdf`;
  }

  private suggestExcelToDocxName(originalName: string): string {
    const base = originalName.replace(/\.(xlsx|xls)$/i, '');
    return `${base}.docx`;
  }

  private isDocxFile(file: File): boolean {
    return file.name.toLowerCase().endsWith('.docx');
  }

  private isPdfFile(file: File): boolean {
    return file.name.toLowerCase().endsWith('.pdf');
  }

  private isRasterImageFile(file: File): boolean {
    const n = file.name.toLowerCase();
    return n.endsWith('.png') || n.endsWith('.jpg') || n.endsWith('.jpeg');
  }

  private suggestPdfFileName(originalName: string): string {
    const base = originalName.replace(/\.docx$/i, '');
    return `${base}.pdf`;
  }

  private suggestFileName(originalName: string, ext: 'DOCX' | 'XLSX'): string {
    const base = originalName.replace(/\.[^/.]+$/, '');
    return `${base}.${ext.toLowerCase()}`;
  }

  private suggestImageToPdfName(originalName: string): string {
    const base = originalName.replace(/\.[^/.]+$/i, '');
    return `${base}.pdf`;
  }

  private suggestImageToDocxName(originalName: string): string {
    const base = originalName.replace(/\.[^/.]+$/i, '');
    return `${base}.docx`;
  }

  private detectTypeFromFileName(fileName: string): string {
    const lower = fileName.toLowerCase();
    if (lower.endsWith('.pdf')) return 'PDF';
    if (lower.endsWith('.docx') || lower.endsWith('.doc')) return 'Word';
    if (lower.endsWith('.xlsx') || lower.endsWith('.xls')) return 'Excel';
    if (lower.endsWith('.png') || lower.endsWith('.jpg') || lower.endsWith('.jpeg')) return 'Image';
    return this.newDocument.type || 'PDF';
  }

  private fileBaseNameWithoutExtension(fileName: string): string {
    const i = fileName.lastIndexOf('.');
    return i > 0 ? fileName.slice(0, i) : fileName;
  }

  openConsultDocument(doc: DocumentModel): void {
    this.errorMessage = '';
    this.documentService.getDocument(doc.id).subscribe({
      next: (d) => {
        this.consultedDocument = d;
        this.isConsultModalOpen = true;
      },
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur lors du chargement du document';
      }
    });
  }

  closeConsultDocument(): void {
    this.isConsultModalOpen = false;
    this.consultedDocument = null;
  }

  openEditDocument(doc: DocumentModel): void {
    this.errorMessage = '';
    this.editingDocumentId = doc.id;
    this.editDocument = {
      title: doc.title,
      type: doc.type,
      author: doc.author,
      description: doc.description ?? '',
      contenu: doc.contenu ?? ''
    };
    this.isEditModalOpen = true;
  }

  closeEditDocument(): void {
    this.isEditModalOpen = false;
    this.editingDocumentId = null;
    this.editDocument = { title: '', type: '', author: '', description: '', contenu: '' };
  }

  saveEditDocument(): void {
    if (this.editingDocumentId == null) {
      return;
    }
    if (!this.editDocument.title?.trim() || !this.editDocument.type?.trim() || !this.editDocument.author?.trim()) {
      this.errorMessage = 'Titre, type et auteur sont obligatoires.';
      return;
    }
    this.documentService.updateDocument(this.editingDocumentId, this.editDocument).subscribe({
      next: () => {
        this.closeEditDocument();
        this.loadDocuments();
      },
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur lors de la modification';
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

  downloadDocument(doc: DocumentModel): void {
    this.documentService.downloadDocument(doc.id).subscribe({
      next: (blob) => this.triggerDownload(blob, doc.currentFileName || `${doc.title}.bin`),
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur lors du téléchargement';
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

  onStatusFilterChange(value: string): void {
    this.statusSearch = (value as DocumentStatus | '') || '';
    this.loadDocuments();
  }

  onToggleArchived(): void {
    this.showArchived = !this.showArchived;
    if (this.showArchived) {
      this.showTrash = false;
    }
    this.loadDocuments();
  }

  onToggleTrash(): void {
    this.showTrash = !this.showTrash;
    if (this.showTrash) {
      this.showArchived = false;
    }
    this.loadDocuments();
  }

  logout(): void {
    this.authService.logout();
    this.router.navigate(['/login']);
  }

  statusLabel(statut: DocumentStatus): string {
    switch (statut) {
      case 'EN_ATTENTE':
        return 'En attente';
      case 'VALIDE':
        return 'Validé';
      case 'REJETE':
        return 'Rejeté';
      case 'ARCHIVE':
        return 'Archivé';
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
      case 'ARCHIVE':
        return 'status-archived';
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

  getSelectedNewDocumentFileName(): string {
    return this.selectedNewDocumentFile?.name || 'Aucun fichier';
  }

  private isAllowedFileType(file: File): boolean {
    const name = file.name.toLowerCase();
    return (
      name.endsWith('.pdf') ||
      name.endsWith('.doc') ||
      name.endsWith('.docx') ||
      name.endsWith('.xlsx') ||
      name.endsWith('.xls') ||
      name.endsWith('.png') ||
      name.endsWith('.jpg') ||
      name.endsWith('.jpeg')
    );
  }

  private triggerDownload(blob: Blob, fileName: string): void {
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = fileName;
    link.click();
    window.URL.revokeObjectURL(url);
  }
}
