import { Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable } from 'rxjs';

export type DocumentStatus = 'EN_ATTENTE' | 'VALIDE' | 'REJETE' | 'ARCHIVE';

export interface DocumentVersion {
  id: number;
  versionNumber: number;
  fileName: string;
  uploadedAt: string;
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
  validationComment?: string | null;
  validationDate?: string | null;
  deleted?: boolean;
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

  constructor(private http: HttpClient) {}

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

  uploadNewDocument(file: File, payload: { title: string; type: string; author: string }): Observable<DocumentModel> {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('title', payload.title);
    formData.append('type', payload.type);
    formData.append('author', payload.author);
    return this.http.post<DocumentModel>(`${this.apiUrl}/upload`, formData, { headers: this.buildHeaders() });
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
    return this.http.get(`${this.apiUrl}/${id}/download`, { headers: this.buildHeaders(), responseType: 'blob' });
  }

  downloadVersion(documentId: number, versionId: number): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/${documentId}/versions/${versionId}/download`, { headers: this.buildHeaders(), responseType: 'blob' });
  }

  private buildHeaders(): HttpHeaders {
    const token = localStorage.getItem('token') || '';
    return new HttpHeaders({
      Authorization: `Bearer ${token}`
    });
  }
}
