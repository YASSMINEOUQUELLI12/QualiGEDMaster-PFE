import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, from, throwError } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { StorageService } from './storage.service';

export interface DocumentDownloadResult {
  blob: Blob;
  contentType: string | null;
  status: number;
  url: string;
}

export type DocumentStatus = 'EN_ATTENTE' | 'VALIDE' | 'REJETE' | 'ARCHIVE';

export type VersionOrigin = 'INITIAL' | 'REPLACEMENT' | 'CONVERSION' | 'RESTORED';

export interface DocumentVersion {
  id: number;
  versionNumber: number;
  fileName: string;
  author?: string;
  uploadedAt: string;
  versionOrigin?: VersionOrigin | null;
  conversionTargetFormat?: string | null;
  derivedFromVersionNumber?: number | null;
}

export interface DocumentModel {
  id: number;
  title: string;
  description?: string | null;
  contenu?: string | null;
  type: string;
  author: string;
  dateCreation: string;
  statut: DocumentStatus;
  currentVersion: number;
  currentFileName: string | null;
  storageObjectKey?: string | null;
  storageBucket?: string | null;
  validationComment?: string | null;
  validationDate?: string | null;
  deleted?: boolean;
  sourceDocumentId?: number | null;
  conversionTargetFormat?: string | null;
  /** Présent lors d'une recherche FULLTEXT côté API */
  relevanceScore?: number | null;
  versions: DocumentVersion[];
}

export interface DocumentSearchResponse {
  items: DocumentModel[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

@Injectable({
  providedIn: 'root'
})
export class DocumentService {
  private readonly apiUrl = '/api/documents';

  constructor(
    private http: HttpClient,
    private storageService: StorageService
  ) {}

  getDocuments(filters?: {
    title?: string;
    type?: string;
    author?: string;
    status?: DocumentStatus | '';
    fromDate?: string;
    toDate?: string;
    page?: number;
    size?: number;
    archived?: boolean;
    deleted?: boolean;
    /** Propriété JPA : dateCreation, title, author, type, statut, relevance (recherche FULLTEXT uniquement) */
    sort?: string;
    direction?: 'ASC' | 'DESC';
  }): Observable<DocumentSearchResponse> {
    const params = new URLSearchParams();
    if (filters?.title) params.append('title', filters.title);
    if (filters?.type) params.append('type', filters.type);
    if (filters?.author) params.append('author', filters.author);
    if (filters?.status) params.append('status', filters.status);
    if (filters?.fromDate) params.append('fromDate', filters.fromDate);
    if (filters?.toDate) params.append('toDate', filters.toDate);
    if (filters?.page !== undefined) params.append('page', String(filters.page));
    if (filters?.size !== undefined) params.append('size', String(filters.size));
    if (filters?.archived) params.append('archived', 'true');
    if (filters?.deleted) params.append('deleted', 'true');
    if (filters?.sort) params.append('sort', filters.sort);
    if (filters?.direction) params.append('direction', filters.direction);
    const query = params.toString();
    const url = query ? `${this.apiUrl}?${query}` : this.apiUrl;
    return this.http.get<DocumentSearchResponse>(url, { headers: this.buildHeaders() });
  }

  createDocument(payload: { title: string; type: string; author: string }): Observable<DocumentModel> {
    return this.http.post<DocumentModel>(this.apiUrl, payload, { headers: this.buildHeaders() });
  }

  getDocument(id: number): Observable<DocumentModel> {
    return this.http.get<DocumentModel>(`${this.apiUrl}/${id}`, { headers: this.buildHeaders() });
  }

  updateDocument(id: number, payload: {
    title: string;
    type: string;
    author: string;
    description?: string | null;
    contenu?: string | null;
  }): Observable<DocumentModel> {
    return this.http.put<DocumentModel>(`${this.apiUrl}/${id}`, payload, { headers: this.buildHeaders() });
  }

  uploadDocument(id: number, file: File): Observable<DocumentModel> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<DocumentModel>(`${this.apiUrl}/${id}/upload`, formData, { headers: this.buildHeaders() });
  }

  restoreVersionAsCurrent(documentId: number, versionId: number): Observable<DocumentModel> {
    return this.http.patch<DocumentModel>(
      `${this.apiUrl}/${documentId}/versions/${versionId}/restore-current`,
      {},
      { headers: this.buildHeaders() }
    );
  }

  uploadNewDocument(file: File, payload: { title: string; type: string; author: string }): Observable<DocumentModel> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('title', payload.title);
    formData.append('type', payload.type);
    formData.append('author', payload.author);
    return this.http.post<DocumentModel>(`${this.apiUrl}/upload`, formData, { headers: this.buildHeaders() });
  }

  registerConvertedDocument(sourceDocumentId: number, file: File, targetFormat: string): Observable<DocumentModel> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('targetFormat', targetFormat);
    return this.http
      .post<DocumentModel>(`${this.apiUrl}/${sourceDocumentId}/register-converted`, formData, {
        headers: this.buildHeaders()
      })
      .pipe(catchError((err) => this.mapDownloadError(err)));
  }

  changeStatus(id: number, statut: DocumentStatus, validationComment?: string): Observable<DocumentModel> {
    return this.http.patch<DocumentModel>(`${this.apiUrl}/${id}/status`, { statut, validationComment }, { headers: this.buildHeaders() });
  }

  deleteDocument(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`, { headers: this.buildHeaders() });
  }

  archiveDocument(id: number): Observable<DocumentModel> {
    return this.http.patch<DocumentModel>(`${this.apiUrl}/${id}/archive`, {}, { headers: this.buildHeaders() });
  }

  restoreDocument(id: number): Observable<DocumentModel> {
    return this.http.patch<DocumentModel>(`${this.apiUrl}/${id}/restore`, {}, { headers: this.buildHeaders() });
  }

  hardDeleteDocument(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}/hard`, { headers: this.buildHeaders() });
  }

  downloadDocument(id: number): Observable<Blob> {
    return this.downloadDocumentWithMeta(id).pipe(map((r) => r.blob));
  }

  /**
   * Télécharge le fichier source pour une conversion : MinIO direct si possible, sinon document-service.
   */
  downloadSourceForConversion(doc: DocumentModel): Observable<Blob> {
    const storageKey = doc.storageObjectKey?.trim();
    if (storageKey && this.storageService.isDocumentStorageFile(storageKey)) {
      return this.storageService.downloadFile(storageKey).pipe(
        catchError((storageErr) =>
          from(this.extractHttpErrorMessage(storageErr)).pipe(
            switchMap((storageMsg) => {
              console.warn('[Conversion] téléchargement MinIO échoué, repli document-service:', storageMsg);
              return this.downloadDocument(doc.id);
            })
          )
        )
      );
    }
    return this.downloadDocument(doc.id);
  }

  downloadVersion(documentId: number, versionId: number): Observable<Blob> {
    return this.downloadVersionWithMeta(documentId, versionId).pipe(map((r) => r.blob));
  }

  /** Téléchargement avec métadonnées HTTP (aperçu / diagnostic). */
  downloadDocumentWithMeta(id: number): Observable<DocumentDownloadResult> {
    const url = `${this.apiUrl}/${id}/download`;
    return this.http
      .get(url, { headers: this.buildHeaders(), responseType: 'blob', observe: 'response' })
      .pipe(
        map((res) => ({
          blob: res.body ?? new Blob(),
          contentType: res.headers.get('Content-Type'),
          status: res.status,
          url
        })),
        catchError((err) => this.mapDownloadError(err))
      );
  }

  downloadVersionWithMeta(documentId: number, versionId: number): Observable<DocumentDownloadResult> {
    const url = `${this.apiUrl}/${documentId}/versions/${versionId}/download`;
    return this.http
      .get(url, { headers: this.buildHeaders(), responseType: 'blob', observe: 'response' })
      .pipe(
        map((res) => ({
          blob: res.body ?? new Blob(),
          contentType: res.headers.get('Content-Type'),
          status: res.status,
          url
        })),
        catchError((err) => this.mapDownloadError(err))
      );
  }

  private mapDownloadError(err: unknown): Observable<never> {
    return from(this.extractHttpErrorMessage(err)).pipe(
      switchMap((message) => throwError(() => new Error(message)))
    );
  }

  private async extractHttpErrorMessage(err: unknown): Promise<string> {
    const anyErr = err as { error?: unknown; message?: string; status?: number };
    if (anyErr?.error instanceof Blob) {
      try {
        const text = await anyErr.error.text();
        if (text) {
          try {
            const json = JSON.parse(text) as { message?: string };
            if (json.message) {
              return json.message;
            }
          } catch {
            return text;
          }
        }
      } catch {
        /* ignore */
      }
    }
    if (typeof anyErr?.error === 'object' && anyErr?.error !== null && 'message' in (anyErr.error as object)) {
      const msg = (anyErr.error as { message?: string }).message;
      if (msg) {
        return msg;
      }
    }
    if (anyErr?.status === 404) {
      return 'Fichier introuvable. Vérifiez qu’un fichier a bien été uploadé pour ce document.';
    }
    if (anyErr?.status === 0) {
      return 'Impossible de joindre le service documents (timeout ou serveur arrêté). Relancez Docker : docker compose up -d document-service storage-service api-gateway';
    }
    if (anyErr?.status === 502 || anyErr?.status === 503) {
      return 'Service documents ou stockage MinIO indisponible. Vérifiez que document-service et storage-service sont démarrés.';
    }
    if (anyErr?.status === 504) {
      return 'Délai dépassé lors du téléchargement du fichier source. Redémarrez les conteneurs Docker puis réessayez.';
    }
    if (anyErr?.status === 401) {
      return 'Session expirée — reconnectez-vous puis relancez la conversion.';
    }
    return anyErr?.message || 'Erreur lors du téléchargement';
  }

  private buildHeaders(): HttpHeaders {
    const token = localStorage.getItem('token') || '';
    return new HttpHeaders({
      Authorization: `Bearer ${token}`
    });
  }
}
