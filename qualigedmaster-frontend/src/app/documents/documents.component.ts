import { ChangeDetectorRef, Component, OnInit, OnDestroy, HostListener, ViewChild, ElementRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { Router } from '@angular/router';
import { DocumentDownloadResult, DocumentModel, DocumentService, DocumentStatus } from '../services/document.service';
import { AuthService } from '../services/auth.service';
import { ConversionService } from '../services/conversion.service';
import { AiSummaryService } from '../services/ai-summary.service';
import { StorageService } from '../services/storage.service';
import { ActionTooltipDirective } from '../shared/action-tooltip.directive';
import { DOCUMENT_TYPE_ASSETS } from './document-type-assets';
import {
  canConvertDocument as isDocumentConvertible,
  ConversionTargetFormat,
  DocumentConversionOption,
  documentHasStoredFile,
  getConversionOptionsForDocument,
  resolveConversionSourceFileName
} from './document-conversion-options';

type ConsultPreviewKind = 'loading' | 'pdf' | 'image' | 'unsupported' | 'no-file' | 'error';

@Component({
  selector: 'app-documents',
  standalone: true,
  imports: [CommonModule, FormsModule, ActionTooltipDirective],
  templateUrl: './documents.component.html',
  styleUrls: ['./documents-page.css', './edit-document-modal.css', './convert-document-modal.css', './ai-summary-modal.css']
})
export class DocumentsComponent implements OnInit, OnDestroy {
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
  consultPreviewKind: ConsultPreviewKind = 'loading';
  consultPreviewError = '';
  consultPreviewFileName = '';
  consultPreviewVersionId: number | null = null;
  consultPreviewSafeUrl: SafeResourceUrl | null = null;
  consultPreviewObjectUrl: string | null = null;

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
    { label: 'Word', value: 'Word', iconSrc: DOCUMENT_TYPE_ASSETS.word },
    { label: 'PDF', value: 'PDF', iconSrc: DOCUMENT_TYPE_ASSETS.pdf },
    { label: 'Image', value: 'Image', iconSrc: DOCUMENT_TYPE_ASSETS.image },
    { label: 'Excel', value: 'Excel', iconSrc: DOCUMENT_TYPE_ASSETS.excel }
  ];

  newDocument = {
    title: '',
    type: '',
    author: ''
  };

  selectedNewDocumentFile: File | null = null;
  loading = false;
  errorMessage = '';
  successMessage = '';
  creatingDocument = false;

  kpiTotal = 0;
  kpiPending = 0;
  kpiValidated = 0;
  kpiExpired = 0;
  kpiThisMonth = 0;
  storageUsedLabel = '…';
  storageUsedPercent = 0;

  listViewMode: 'list' | 'grid' = 'list';
  sortMode: 'recent' | 'oldest' | 'title' = 'recent';
  showAdvancedFilters = false;

  isConvertModalOpen = false;
  convertModalDoc: DocumentModel | null = null;
  convertModalOptions: DocumentConversionOption[] = [];
  convertModalTarget: ConversionTargetFormat = 'PDF';
  convertModalFileSizeLabel = '';
  convertingListDoc = false;
  convertModalSourceFileName = '';

  isSummaryModalOpen = false;
  summaryModalDoc: DocumentModel | null = null;
  summaryText = '';
  summaryError = '';
  summaryLoading = false;
  summaryLoadingHint = '';
  summaryGeneratedAt: Date | null = null;
  summaryCopySuccess = false;

  /** Menu « Type » nouveau document (icônes assets). */
  isCreateTypeMenuOpen = false;
  @ViewChild('createTypeRoot') createTypeRoot?: ElementRef<HTMLElement>;

  /** Menu « Type » modale modifier document. */
  isEditTypeMenuOpen = false;
  @ViewChild('editTypeRoot') editTypeRoot?: ElementRef<HTMLElement>;

  currentUser: { userId: number; email: string; firstName: string; lastName: string } | null = null;
  userInitials = 'U';
  userFullName = 'Utilisateur';
  userRole = 'Utilisateur';

  constructor(
    private documentService: DocumentService,
    private conversionService: ConversionService,
    private aiSummaryService: AiSummaryService,
    private authService: AuthService,
    private storageService: StorageService,
    private sanitizer: DomSanitizer,
    private cdr: ChangeDetectorRef,
    private router: Router
  ) {}

  private readonly consultPreviewLogPrefix = '[ConsultPreview]';

  ngOnDestroy(): void {
    this.revokeConsultPreview();
  }

  ngOnInit(): void {
    this.loadUserProfile();
    this.loadDocuments();
    this.refreshKpi();
    this.loadStorageStats();
  }

  get sortedDocuments(): DocumentModel[] {
    const list = [...this.documents];
    if (this.sortMode === 'title') {
      return list.sort((a, b) => a.title.localeCompare(b.title, 'fr'));
    }
    if (this.sortMode === 'oldest') {
      return list.sort((a, b) => new Date(a.dateCreation).getTime() - new Date(b.dateCreation).getTime());
    }
    return list.sort((a, b) => new Date(b.dateCreation).getTime() - new Date(a.dateCreation).getTime());
  }

  get kpiValidatedPercent(): string {
    if (!this.kpiTotal) {
      return '0.0%';
    }
    return `${((this.kpiValidated / this.kpiTotal) * 100).toFixed(1)}%`;
  }

  scrollToNewDocument(): void {
    document.getElementById('nouveau-document')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  triggerFileBrowse(event?: Event): void {
    event?.stopPropagation();
    document.getElementById('doc-file')?.click();
  }

  toggleAdvancedFilters(): void {
    this.showAdvancedFilters = !this.showAdvancedFilters;
  }

  resetSearchFilters(): void {
    this.titleSearch = '';
    this.typeSearch = '';
    this.authorSearch = '';
    this.statusSearch = '';
    this.fromDateSearch = '';
    this.toDateSearch = '';
    this.showArchived = false;
    this.showTrash = false;
    this.showAdvancedFilters = false;
    this.loadDocuments();
  }

  getAuthorInitials(author: string): string {
    const parts = (author || '').trim().split(/\s+/).filter(Boolean);
    if (!parts.length) {
      return '??';
    }
    if (parts.length === 1) {
      return parts[0].slice(0, 2).toUpperCase();
    }
    return (parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
  }

  getFileTypeIconSrc(type: string): string {
    switch (this.getDocumentTypeClass(type)) {
      case 'pdf':
        return DOCUMENT_TYPE_ASSETS.pdf;
      case 'excel':
        return DOCUMENT_TYPE_ASSETS.excel;
      case 'image':
        return DOCUMENT_TYPE_ASSETS.image;
      case 'word':
        return DOCUMENT_TYPE_ASSETS.word;
      default:
        return DOCUMENT_TYPE_ASSETS.all;
    }
  }

  statusPillClass(statut: DocumentStatus): string {
    switch (statut) {
      case 'EN_ATTENTE':
        return 'status-pill--pending';
      case 'VALIDE':
        return 'status-pill--validated';
      case 'REJETE':
        return 'status-pill--rejected';
      case 'ARCHIVE':
        return 'status-pill--archived';
      default:
        return 'status-pill--archived';
    }
  }

  canSummarizeDocument(doc: DocumentModel): boolean {
    if (!documentHasStoredFile(doc)) {
      return false;
    }
    const fileName = (resolveConversionSourceFileName(doc) || '').toLowerCase();
    if (fileName.endsWith('.pdf')) {
      return true;
    }
    return isDocumentConvertible(doc);
  }

  openSummaryModal(doc: DocumentModel): void {
    this.summaryModalDoc = doc;
    this.summaryText = '';
    this.summaryError = '';
    this.summaryLoading = false;
    this.summaryLoadingHint = '';
    this.summaryGeneratedAt = null;
    this.summaryCopySuccess = false;
    this.isSummaryModalOpen = true;
  }

  closeSummaryModal(): void {
    this.isSummaryModalOpen = false;
    this.summaryModalDoc = null;
    this.summaryText = '';
    this.summaryError = '';
    this.summaryLoading = false;
    this.summaryLoadingHint = '';
    this.summaryGeneratedAt = null;
    this.summaryCopySuccess = false;
  }

  generateDocumentSummary(): void {
    const doc = this.summaryModalDoc;
    if (!doc) {
      return;
    }
    if (!documentHasStoredFile(doc)) {
      this.summaryError = 'Ce document n’a pas de fichier joint. Uploadez un fichier avant de générer un résumé.';
      return;
    }
    this.summaryLoading = true;
    this.summaryLoadingHint = 'Téléchargement du fichier source…';
    this.summaryError = '';
    this.summaryCopySuccess = false;
    this.summaryText = '';
    this.summaryGeneratedAt = null;

    this.documentService.downloadSourceForConversion(doc).subscribe({
      next: (blob) => {
        if (!blob?.size) {
          this.summaryError = 'Le fichier source est vide ou introuvable dans le stockage.';
          this.summaryLoading = false;
          this.summaryLoadingHint = '';
          return;
        }
        const sourceName = resolveConversionSourceFileName(doc) || doc.currentFileName || `${doc.title}.bin`;
        this.runAiSummaryFromSourceBlob(doc, blob, sourceName);
      },
      error: (err: Error) => {
        this.summaryError = err?.message || 'Impossible de télécharger le fichier source.';
        this.summaryLoading = false;
        this.summaryLoadingHint = '';
      }
    });
  }

  private runAiSummaryFromSourceBlob(doc: DocumentModel, sourceBlob: Blob, sourceName: string): void {
    const startSummary = (pdfFile: File) => {
      this.summaryLoadingHint = 'Analyse IA en cours — les gros PDF peuvent prendre plusieurs minutes…';
      this.aiSummaryService.summarizePdf(pdfFile).subscribe({
        next: (response) => {
          if (!response?.success || !response.summary?.trim()) {
            this.summaryError = 'Aucun résumé retourné par le service.';
            return;
          }
          this.summaryText = response.summary.trim();
          this.summaryGeneratedAt = new Date();
        },
        error: (err: Error) => {
          this.summaryError = err.message || 'Erreur lors de la génération du résumé.';
        },
        complete: () => {
          this.summaryLoading = false;
          this.summaryLoadingHint = '';
        }
      });
    };

    if (sourceName.toLowerCase().endsWith('.pdf')) {
      startSummary(new File([sourceBlob], sourceName, { type: sourceBlob.type || 'application/pdf' }));
      return;
    }

    this.summaryLoadingHint = 'Conversion en PDF avant le résumé IA…';
    const sourceFile = new File([sourceBlob], sourceName, { type: sourceBlob.type || 'application/octet-stream' });
    this.conversionService.convertFile(sourceFile, 'PDF').subscribe({
      next: ({ blob, fileName }) => {
        const pdfName = fileName || `${doc.title.replace(/\s+/g, '_')}.pdf`;
        startSummary(new File([blob], pdfName, { type: blob.type || 'application/pdf' }));
      },
      error: (err: Error) => {
        this.summaryError = err.message || 'Conversion en PDF impossible avant le résumé.';
        this.summaryLoading = false;
        this.summaryLoadingHint = '';
      }
    });
  }

  async copySummaryToClipboard(): Promise<void> {
    if (!this.summaryText) {
      return;
    }
    try {
      await navigator.clipboard.writeText(this.summaryText);
      this.summaryCopySuccess = true;
      setTimeout(() => (this.summaryCopySuccess = false), 2500);
    } catch {
      this.summaryError = 'Copie impossible dans le presse-papiers.';
    }
  }

  downloadSummaryText(): void {
    if (!this.summaryText || !this.summaryModalDoc) {
      return;
    }
    const baseName = (this.summaryModalDoc.currentFileName || this.summaryModalDoc.title).replace(/\.pdf$/i, '');
    const blob = new Blob([this.summaryText], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = `${baseName}-summary.txt`;
    anchor.click();
    URL.revokeObjectURL(url);
  }

  canConvertDocument(doc: DocumentModel): boolean {
    return isDocumentConvertible(doc);
  }

  openConvertModal(doc: DocumentModel): void {
    const options = getConversionOptionsForDocument(doc);
    if (!options.length) {
      return;
    }
    this.convertModalDoc = doc;
    this.convertModalSourceFileName = resolveConversionSourceFileName(doc) || doc.currentFileName || doc.title;
    this.convertModalOptions = options;
    this.convertModalTarget = options[0].target;
    this.convertModalFileSizeLabel = '';
    this.isConvertModalOpen = true;
    this.documentService.downloadSourceForConversion(doc).subscribe({
      next: (blob) => {
        this.convertModalFileSizeLabel = this.formatBytes(blob.size);
      },
      error: () => {
        this.convertModalFileSizeLabel = '';
      }
    });
  }

  closeConvertModal(): void {
    this.isConvertModalOpen = false;
    this.convertModalDoc = null;
    this.convertModalSourceFileName = '';
    this.convertModalOptions = [];
    this.convertModalFileSizeLabel = '';
    this.convertingListDoc = false;
  }

  runListConversion(): void {
    const doc = this.convertModalDoc;
    if (!doc) {
      return;
    }
    this.convertingListDoc = true;
    this.errorMessage = '';
    const target = this.convertModalTarget;
    const sourceName = this.convertModalSourceFileName || doc.currentFileName || `${doc.title}.bin`;
    console.info('[Conversion] 1/3 — téléchargement source', { documentId: doc.id, sourceName, target });

    this.documentService.downloadSourceForConversion(doc).subscribe({
      next: (blob) => {
        if (!blob?.size) {
          console.error('[Conversion] 1/3 — fichier source vide');
          this.errorMessage = 'Le fichier source est vide ou introuvable. Ré-uploadez le document puis réessayez.';
          this.convertingListDoc = false;
          return;
        }
        console.info('[Conversion] 1/3 — source récupérée', { bytes: blob.size, type: blob.type });
        const sourceFile = new File([blob], sourceName, { type: blob.type || 'application/octet-stream' });
        console.info('[Conversion] 2/3 — envoi convert-upload', { fileName: sourceFile.name, target });

        this.conversionService.convertFile(sourceFile, target).subscribe({
          next: ({ blob: converted, fileName, contentType }) => {
            console.info('[Conversion] 2/3 — conversion réussie', {
              outName: fileName,
              bytes: converted.size,
              contentType
            });
            const outName = fileName || `converted.${target.toLowerCase()}`;
            const outFile = new File([converted], outName, { type: contentType || 'application/octet-stream' });
            console.info('[Conversion] 3/3 — enregistrement register-converted', { documentId: doc.id, outName, target });

            this.documentService.registerConvertedDocument(doc.id, outFile, target).subscribe({
              next: () => {
                console.info('[Conversion] 3/3 — nouvelle version enregistrée');
                this.successMessage = 'Conversion enregistrée comme nouvelle version du document.';
                this.closeConvertModal();
                this.loadDocuments();
                this.refreshKpi();
              },
              error: (err) => {
                console.error('[Conversion] 3/3 — échec register-converted', err);
                this.errorMessage = this.extractErrorMessage(
                  err,
                  'Erreur lors de l’enregistrement de la conversion'
                );
                this.convertingListDoc = false;
              }
            });
          },
          error: (e: Error) => {
            console.error('[Conversion] 2/3 — échec convert-upload', e);
            this.errorMessage = this.extractErrorMessage(e, 'Erreur lors de la conversion');
            this.convertingListDoc = false;
          }
        });
      },
      error: (err) => {
        console.error('[Conversion] 1/3 — échec téléchargement source', err);
        this.errorMessage = this.extractErrorMessage(
          err,
          'Erreur lors du téléchargement du fichier source'
        );
        this.convertingListDoc = false;
      }
    });
  }

  private extractErrorMessage(err: unknown, fallback: string): string {
    if (err instanceof Error && err.message?.trim()) {
      return err.message;
    }
    const httpErr = err as { error?: { message?: string } | string; message?: string };
    if (typeof httpErr?.error === 'object' && httpErr.error?.message?.trim()) {
      return httpErr.error.message;
    }
    if (typeof httpErr?.error === 'string' && httpErr.error.trim()) {
      return httpErr.error;
    }
    if (httpErr?.message?.trim()) {
      return httpErr.message;
    }
    return fallback;
  }

  refreshKpi(): void {
    this.documentService
      .getDocuments({ page: 0, size: 1000, archived: false, deleted: false })
      .subscribe({
        next: (data) => {
          const items = data.items || [];
          this.kpiTotal = data.totalElements ?? items.length;
          this.kpiPending = items.filter((d) => d.statut === 'EN_ATTENTE').length;
          this.kpiValidated = items.filter((d) => d.statut === 'VALIDE').length;
          this.kpiExpired = items.filter((d) => d.statut === 'ARCHIVE').length;
          const now = new Date();
          this.kpiThisMonth = items.filter((d) => {
            const created = new Date(d.dateCreation);
            return created.getMonth() === now.getMonth() && created.getFullYear() === now.getFullYear();
          }).length;
        }
      });
  }

  loadStorageStats(): void {
    this.storageService.getStats().subscribe({
      next: (stats) => {
        const total = stats.totalBytes || 500 * 1024 * 1024 * 1024;
        this.storageUsedLabel = `${this.formatBytes(stats.usedBytes)} / ${this.formatBytes(total)}`;
        this.storageUsedPercent = stats.usedPercent ?? 0;
      },
      error: () => {
        this.storageUsedLabel = '—';
        this.storageUsedPercent = 0;
      }
    });
  }

  private formatBytes(value: number): string {
    if (!value) {
      return '0 B';
    }
    const units = ['B', 'KB', 'MB', 'GB', 'TB'];
    const idx = Math.min(Math.floor(Math.log(value) / Math.log(1024)), units.length - 1);
    const scaled = value / Math.pow(1024, idx);
    const digits = scaled >= 10 || idx === 0 ? 0 : 1;
    return `${scaled.toFixed(digits)} ${units[idx]}`;
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(ev: MouseEvent): void {
    const t = ev.target;
    if (!(t instanceof Node)) {
      return;
    }
    if (this.isCreateTypeMenuOpen) {
      const root = this.createTypeRoot?.nativeElement;
      if (root && !root.contains(t)) {
        this.isCreateTypeMenuOpen = false;
      }
    }
    if (this.isEditTypeMenuOpen) {
      const root = this.editTypeRoot?.nativeElement;
      if (root && !root.contains(t)) {
        this.isEditTypeMenuOpen = false;
      }
    }
  }

  toggleCreateTypeMenu(event: Event): void {
    event.stopPropagation();
    this.isEditTypeMenuOpen = false;
    this.isCreateTypeMenuOpen = !this.isCreateTypeMenuOpen;
  }

  toggleEditTypeMenu(event: Event): void {
    event.stopPropagation();
    this.isCreateTypeMenuOpen = false;
    this.isEditTypeMenuOpen = !this.isEditTypeMenuOpen;
  }

  selectConvertTarget(target: ConversionTargetFormat, event?: Event): void {
    event?.stopPropagation();
    this.convertModalTarget = target;
  }

  getSelectedConvertTargetOption(): DocumentConversionOption | undefined {
    return this.convertModalOptions.find((o) => o.target === this.convertModalTarget);
  }

  getConvertTargetIconSrc(target: ConversionTargetFormat): string {
    switch (target) {
      case 'PDF':
        return DOCUMENT_TYPE_ASSETS.pdf;
      case 'DOCX':
        return DOCUMENT_TYPE_ASSETS.word;
      case 'XLSX':
      case 'CSV':
        return DOCUMENT_TYPE_ASSETS.excel;
      case 'JPG':
      case 'PNG':
        return DOCUMENT_TYPE_ASSETS.image;
      case 'TXT':
        return '/assets/icon-folder.svg';
      case 'HTML':
        return '/assets/icon-folder.svg';
      default:
        return DOCUMENT_TYPE_ASSETS.all;
    }
  }

  getFileTypeIconSrcFromFileName(fileName: string | null | undefined): string {
    if (!fileName?.trim()) {
      return DOCUMENT_TYPE_ASSETS.all;
    }
    const ext = fileName.substring(fileName.lastIndexOf('.')).toLowerCase();
    switch (ext) {
      case '.pdf':
        return DOCUMENT_TYPE_ASSETS.pdf;
      case '.doc':
      case '.docx':
        return DOCUMENT_TYPE_ASSETS.word;
      case '.xls':
      case '.xlsx':
        return DOCUMENT_TYPE_ASSETS.excel;
      case '.jpg':
      case '.jpeg':
      case '.png':
        return DOCUMENT_TYPE_ASSETS.image;
      default:
        return DOCUMENT_TYPE_ASSETS.all;
    }
  }

  selectEditDocumentType(value: string, event?: Event): void {
    event?.stopPropagation();
    this.editDocument.type = value;
    this.isEditTypeMenuOpen = false;
  }

  getSelectedEditTypeOption(): { label: string; value: string; iconSrc: string } | undefined {
    return this.documentTypeOptions.find((o) => o.value === this.editDocument.type);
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
    this.creatingDocument = true;
    this.errorMessage = '';
    const upload$ = this.selectedNewDocumentFile
      ? this.documentService.uploadNewDocument(this.selectedNewDocumentFile, this.newDocument)
      : this.documentService.createDocument(this.newDocument);
    upload$.subscribe({
      next: () => {
        this.newDocument = { title: '', type: '', author: '' };
        this.selectedNewDocumentFile = null;
        this.creatingDocument = false;
        this.successMessage = 'Document créé avec succès.';
        this.loadDocuments();
        this.refreshKpi();
      },
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur lors de la création du document';
        this.creatingDocument = false;
      }
    });
  }

  onNewDocumentFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      const file = input.files[0];
      if (!this.isAllowedFileType(file)) {
        this.errorMessage = 'Formats autorisés : PDF, DOC, DOCX, XLS, XLSX, JPG, JPEG, PNG.';
        this.selectedNewDocumentFile = null;
        return;
      }
      this.errorMessage = '';
      this.selectedNewDocumentFile = file;
      this.newDocument.type = this.detectTypeFromFileName(file.name);
      if (!this.newDocument.title?.trim()) {
        this.newDocument.title = this.fileBaseNameWithoutExtension(file.name);
      }
    }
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
        this.consultPreviewVersionId = null;
        this.isConsultModalOpen = true;
        this.loadConsultPreview();
      },
      error: (err) => {
        this.errorMessage = err?.error?.message || 'Erreur lors du chargement du document';
      }
    });
  }

  closeConsultDocument(): void {
    this.isConsultModalOpen = false;
    this.consultedDocument = null;
    this.revokeConsultPreview();
  }

  onConsultVersionChange(versionId: string): void {
    const doc = this.consultedDocument;
    if (!doc) {
      return;
    }
    const id = Number(versionId);
    if (!id) {
      this.consultPreviewVersionId = null;
      this.loadConsultPreview();
      return;
    }
    const version = doc.versions?.find((v) => v.id === id);
    if (!version) {
      return;
    }
    this.consultPreviewVersionId = id;
    this.loadConsultPreview(version.id, version.fileName);
  }

  retryConsultPreview(): void {
    this.loadConsultPreview(this.consultPreviewVersionId ?? undefined, this.consultPreviewFileName || undefined);
  }

  /** Téléchargement depuis le visualiseur (version affichée ou actuelle). */
  consultDownloadPreview(): void {
    const doc = this.consultedDocument;
    if (!doc) {
      return;
    }
    const fileName = this.consultPreviewFileName || doc.currentFileName || `${doc.title}.bin`;
    if (this.consultPreviewVersionId != null) {
      this.documentService.downloadVersion(doc.id, this.consultPreviewVersionId).subscribe({
        next: (blob) => this.triggerDownload(blob, fileName),
        error: (err) => {
          this.consultPreviewError = err?.message || 'Erreur lors du téléchargement';
          if (this.isConsultModalOpen) {
            this.consultPreviewKind = 'error';
          }
        }
      });
      return;
    }
    this.downloadDocument(doc);
  }

  private loadConsultPreview(versionId?: number, fileName?: string): void {
    const doc = this.consultedDocument;
    if (!doc) {
      return;
    }

    this.revokeConsultPreview();
    this.consultPreviewKind = 'loading';
    this.consultPreviewError = '';
    this.consultPreviewSafeUrl = null;

    const resolvedFileName = fileName ?? doc.currentFileName;
    if (!resolvedFileName?.trim()) {
      this.consultPreviewKind = 'no-file';
      this.consultPreviewFileName = '';
      return;
    }

    this.consultPreviewFileName = resolvedFileName;
    const previewKind = this.resolvePreviewKind(resolvedFileName);
    if (previewKind === 'unsupported') {
      this.consultPreviewKind = 'unsupported';
      return;
    }

    const download$ =
      versionId != null
        ? this.documentService.downloadVersionWithMeta(doc.id, versionId)
        : this.documentService.downloadDocumentWithMeta(doc.id);

    console.info(this.consultPreviewLogPrefix, 'Début téléchargement', {
      documentId: doc.id,
      versionId: versionId ?? 'current',
      fileName: resolvedFileName,
      previewKind,
      apiPath: versionId != null ? `/api/documents/${doc.id}/versions/${versionId}/download` : `/api/documents/${doc.id}/download`
    });

    download$.subscribe({
      next: async (result) => {
        try {
          await this.applyPreviewFromDownload(result, resolvedFileName, previewKind);
        } catch (err: unknown) {
          const message = err instanceof Error ? err.message : 'Impossible de charger l’aperçu du document.';
          console.error(this.consultPreviewLogPrefix, 'Échec traitement blob', err);
          this.consultPreviewKind = 'error';
          this.consultPreviewError = message;
          this.cdr.markForCheck();
        }
      },
      error: (err: Error) => {
        console.error(this.consultPreviewLogPrefix, 'Erreur HTTP téléchargement', {
          message: err?.message,
          documentId: doc.id,
          versionId
        });
        this.consultPreviewKind = 'error';
        this.consultPreviewError = err?.message || 'Impossible de charger l’aperçu du document.';
        this.cdr.markForCheck();
      }
    });
  }

  private async applyPreviewFromDownload(
    result: DocumentDownloadResult,
    fileName: string,
    previewKind: 'pdf' | 'image'
  ): Promise<void> {
    const { blob, contentType, status, url } = result;
    console.info(this.consultPreviewLogPrefix, 'Réponse HTTP', {
      url,
      status,
      contentTypeHeader: contentType,
      blobSize: blob.size,
      blobType: blob.type
    });

    if (status < 200 || status >= 300) {
      throw new Error(`Réponse HTTP inattendue (${status})`);
    }
    if (blob.size === 0) {
      throw new Error('Fichier vide (0 octet) — vérifiez MinIO / le stockage.');
    }

    await this.assertPreviewBlobContent(blob, fileName, previewKind);

    const mime = this.resolvePreviewMimeType(fileName, blob.type, contentType);
    const typedBlob = new Blob([blob], { type: mime });
    const objectUrl = URL.createObjectURL(typedBlob);

    this.consultPreviewObjectUrl = objectUrl;
    this.consultPreviewSafeUrl = this.sanitizer.bypassSecurityTrustResourceUrl(objectUrl);
    this.consultPreviewKind = previewKind;

    console.info(this.consultPreviewLogPrefix, 'Aperçu prêt', {
      objectUrl: objectUrl.substring(0, 48) + '…',
      resolvedMime: mime,
      previewKind: this.consultPreviewKind
    });
    this.cdr.markForCheck();
  }

  private async assertPreviewBlobContent(
    blob: Blob,
    fileName: string,
    previewKind: 'pdf' | 'image'
  ): Promise<void> {
    const blobType = (blob.type || '').toLowerCase();
    if (blobType.includes('json') || blobType.includes('html') || blobType.includes('xml')) {
      const snippet = await blob.text();
      console.error(this.consultPreviewLogPrefix, 'Corps non binaire (JSON/HTML ?)', snippet.slice(0, 400));
      throw new Error('Le serveur n’a pas renvoyé le fichier binaire (réponse JSON ou HTML).');
    }

    if (previewKind === 'pdf') {
      const header = await blob.slice(0, 5).arrayBuffer();
      const sig = String.fromCharCode(...new Uint8Array(header));
      console.info(this.consultPreviewLogPrefix, 'Signature PDF', { sig });
      if (!sig.startsWith('%PDF')) {
        const snippet = await blob.slice(0, 200).text();
        console.error(this.consultPreviewLogPrefix, 'En-tête invalide pour PDF', snippet);
        throw new Error('Le fichier reçu n’est pas un PDF valide (%PDF absent).');
      }
    }
  }

  /** MIME explicite pour le viewer (évite application/octet-stream qui bloque l’iframe PDF). */
  private resolvePreviewMimeType(fileName: string, blobType: string, headerType: string | null): string {
    const fromName = this.guessMimeType(fileName);
    const header = (headerType || '').split(';')[0].trim().toLowerCase();
    const blobT = (blobType || '').toLowerCase();

    if (fromName && fromName !== 'application/octet-stream') {
      return fromName;
    }
    if (header && header !== 'application/octet-stream') {
      return header;
    }
    if (blobT && blobT !== 'application/octet-stream') {
      return blobT;
    }
    return fromName || 'application/octet-stream';
  }

  private resolvePreviewKind(fileName: string): 'pdf' | 'image' | 'unsupported' {
    const ext = fileName.includes('.') ? fileName.substring(fileName.lastIndexOf('.')).toLowerCase() : '';
    if (ext === '.pdf') {
      return 'pdf';
    }
    if (['.png', '.jpg', '.jpeg', '.gif', '.webp', '.bmp'].includes(ext)) {
      return 'image';
    }
    return 'unsupported';
  }

  private guessMimeType(fileName: string): string {
    const ext = fileName.includes('.') ? fileName.substring(fileName.lastIndexOf('.')).toLowerCase() : '';
    switch (ext) {
      case '.pdf':
        return 'application/pdf';
      case '.png':
        return 'image/png';
      case '.jpg':
      case '.jpeg':
        return 'image/jpeg';
      case '.gif':
        return 'image/gif';
      case '.webp':
        return 'image/webp';
      default:
        return 'application/octet-stream';
    }
  }

  private revokeConsultPreview(): void {
    if (this.consultPreviewObjectUrl) {
      URL.revokeObjectURL(this.consultPreviewObjectUrl);
      this.consultPreviewObjectUrl = null;
    }
    this.consultPreviewSafeUrl = null;
    this.consultPreviewKind = 'loading';
    this.consultPreviewError = '';
    this.consultPreviewFileName = '';
    this.consultPreviewVersionId = null;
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
    this.isEditTypeMenuOpen = false;
    this.isEditModalOpen = true;
  }

  closeEditDocument(): void {
    this.isEditTypeMenuOpen = false;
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
      next: () => {
        this.loadDocuments();
        this.refreshKpi();
      },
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
